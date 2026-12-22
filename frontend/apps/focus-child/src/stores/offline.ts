import type {
  OfflineAssessItem,
  OfflineQueueItem,
  OfflineTrainSession,
} from '#/utils/offlineQueue';

import { computed, ref } from 'vue';

import { defineStore } from 'pinia';

import {
  abortChildTrainSessionApi,
  finishChildTrainSessionApi,
  recordChildAssessItemApi,
  syncChildTrainSessionsApi,
} from '#/api/child';
import { ApiError } from '#/api/request';
import { useAuthStore } from '#/stores/auth';
import {
  createQueueId,
  readQueue,
  readQueueFromDb,
  writeQueue,
  writeQueueToDb,
} from '#/utils/offlineQueue';

function toOfflinePayload(payload: OfflineTrainSession) {
  const { childName, origin, title, ...rest } = payload;
  void childName;
  void origin;
  void title;
  return rest;
}

export const useOfflineStore = defineStore('child-offline', () => {
  const auth = useAuthStore();
  const online = ref(
    typeof navigator === 'undefined' ? true : navigator.onLine,
  );
  const queue = ref<OfflineQueueItem[]>([]);
  const syncing = ref(false);
  const lastMessage = ref('');
  let dbWriteChain: Promise<boolean> = Promise.resolve(true);

  const pendingCount = computed(() => queue.value.length);
  const storageKey = computed(() => {
    const operator = auth.operator;
    if (!operator) return '';
    return `aiep_child_offline_${operator.tenantId}_${operator.userId}`;
  });

  function persist(): Promise<boolean> {
    const key = storageKey.value;
    if (!key) return Promise.resolve(false);
    writeQueue(key, queue.value);
    const snapshot = [...queue.value];
    dbWriteChain = dbWriteChain
      .catch(() => false)
      .then(() => writeQueueToDb(key, snapshot));
    return dbWriteChain;
  }

  function loadQueue(): void {
    queue.value = storageKey.value ? readQueue(storageKey.value) : [];
    void hydrateQueue();
  }

  /** 从 IndexedDB 恢复队列（以 localStorage 镜像兜底；按条目 id 去重合并） */
  async function hydrateQueue(): Promise<void> {
    const key = storageKey.value;
    if (!key) return;
    await dbWriteChain.catch(() => false);
    const dbItems = await readQueueFromDb(key);
    if (!key || storageKey.value !== key) return;
    const localItems = readQueue(key);
    if (dbItems === null) {
      queue.value = localItems;
      if (localItems.length > 0) {
        await persist();
      }
      return;
    }
    const seen = new Set(dbItems.map((item) => item.id));
    const merged = [
      ...dbItems,
      ...localItems.filter((item) => !seen.has(item.id)),
    ];
    queue.value = merged;
    if (merged.length === dbItems.length) {
      writeQueue(key, merged);
    } else {
      await persist();
    }
  }

  function reset(): void {
    queue.value = [];
    syncing.value = false;
    lastMessage.value = '';
  }

  function setOnline(value: boolean): void {
    online.value = value;
  }

  function enqueueAssessItem(payload: OfflineAssessItem): OfflineQueueItem {
    loadQueue();
    const item: OfflineQueueItem = {
      createdAt: new Date().toISOString(),
      id: createQueueId(),
      kind: 'assessItem',
      payload,
    };
    queue.value = [...queue.value, item];
    lastMessage.value = '';
    void persist();
    return item;
  }

  async function enqueueTrainSession(
    payload: OfflineTrainSession,
  ): Promise<OfflineQueueItem> {
    loadQueue();
    const item: OfflineQueueItem = {
      createdAt: new Date().toISOString(),
      id: createQueueId(),
      kind: 'trainSession',
      payload,
    };
    queue.value = [...queue.value, item];
    lastMessage.value = '';
    if (storageKey.value) {
      await persist();
    }
    return item;
  }

  function pendingForAssessment(assessmentId: string): OfflineQueueItem[] {
    return queue.value.filter(
      (item) =>
        item.kind === 'assessItem' &&
        item.payload.assessmentId === assessmentId,
    );
  }

  async function syncPending(): Promise<{ dropped: number; synced: number }> {
    if (syncing.value) return { dropped: 0, synced: 0 };
    if (!online.value) {
      lastMessage.value = '现在没有网络，联网后再同步';
      return { dropped: 0, synced: 0 };
    }
    syncing.value = true;
    let synced = 0;
    let dropped = 0;
    const snapshot = [...queue.value];
    const kept: OfflineQueueItem[] = [];
    try {
      let index = 0;
      while (index < snapshot.length) {
        const item = snapshot[index];
        if (!item) {
          index += 1;
          continue;
        }
        if (item.kind === 'assessItem') {
          try {
            await recordChildAssessItemApi(item.payload.assessmentId, {
              reactionMs: item.payload.reactionMs,
              resultLevel: item.payload.resultLevel,
              rounds: item.payload.rounds,
              taskId: item.payload.taskId,
            });
            synced += 1;
          } catch (error) {
            if (error instanceof ApiError && error.code === 401) {
              kept.push(...snapshot.slice(index));
              break;
            }
            if (
              error instanceof ApiError &&
              !error.isNetwork &&
              error.code !== 0
            ) {
              dropped += 1;
            } else {
              kept.push(...snapshot.slice(index));
              break;
            }
          }
          index += 1;
          continue;
        }

        const payload = item.payload;
        if (payload.origin === 'online') {
          try {
            await (payload.status === '1'
              ? finishChildTrainSessionApi(payload.sessionId, {
                  endTime: payload.endTime,
                  metrics: payload.metrics,
                  remark: payload.remark,
                })
              : abortChildTrainSessionApi(payload.sessionId, {
                  endTime: payload.endTime,
                  reason: payload.abortReason || '休息一下',
                }));
            synced += 1;
          } catch (error) {
            if (error instanceof ApiError && error.code === 401) {
              kept.push(...snapshot.slice(index));
              break;
            }
            if (error instanceof ApiError && error.code === 40_904) {
              // 服务端已完成 / 已中止（例如上次响应丢失），按同步成功处理
              synced += 1;
            } else if (
              error instanceof ApiError &&
              (error.isNetwork || error.code === 0)
            ) {
              kept.push(...snapshot.slice(index));
              break;
            } else {
              dropped += 1;
            }
          }
          index += 1;
          continue;
        }

        const batch: Array<
          Extract<OfflineQueueItem, { kind: 'trainSession' }>
        > = [];
        let nextIndex = index;
        while (nextIndex < snapshot.length && batch.length < 50) {
          const candidate = snapshot[nextIndex];
          if (!candidate) {
            nextIndex += 1;
            continue;
          }
          if (
            candidate.kind !== 'trainSession' ||
            candidate.payload.origin === 'online'
          ) {
            break;
          }
          batch.push(candidate);
          nextIndex += 1;
        }
        try {
          await syncChildTrainSessionsApi({
            sessions: batch.map((entry) => toOfflinePayload(entry.payload)),
          });
          synced += batch.length;
          index = nextIndex;
        } catch (error) {
          if (error instanceof ApiError && error.code === 401) {
            kept.push(...snapshot.slice(index));
            break;
          }
          if (
            error instanceof ApiError &&
            (error.isNetwork || error.code === 0)
          ) {
            kept.push(...snapshot.slice(index));
            break;
          }
          if (error instanceof ApiError) {
            dropped += batch.length;
            index = nextIndex;
          } else {
            kept.push(...snapshot.slice(index));
            break;
          }
        }
      }
      queue.value = kept;
      await persist();
      if (synced > 0) {
        lastMessage.value = `已经同步 ${synced} 项${
          dropped > 0 ? `，有 ${dropped} 项需要老师确认` : ''
        }`;
      } else if (dropped > 0) {
        lastMessage.value = `有 ${dropped} 项需要老师确认`;
      } else if (kept.length > 0) {
        lastMessage.value = '现在没有网络，联网后再同步';
      } else {
        lastMessage.value = '';
      }
    } finally {
      syncing.value = false;
    }
    return { dropped, synced };
  }

  return {
    enqueueAssessItem,
    enqueueTrainSession,
    hydrateQueue,
    lastMessage,
    loadQueue,
    online,
    pendingCount,
    pendingForAssessment,
    queue,
    reset,
    setOnline,
    syncPending,
    syncing,
  };
});
