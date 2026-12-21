import type { OfflineAssessItem, OfflineQueueItem } from '#/utils/offlineQueue';

import { computed, ref } from 'vue';

import { defineStore } from 'pinia';

import { recordChildAssessItemApi } from '#/api/child';
import { ApiError } from '#/api/request';
import { useAuthStore } from '#/stores/auth';
import { createQueueId, readQueue, writeQueue } from '#/utils/offlineQueue';

export const useOfflineStore = defineStore('child-offline', () => {
  const auth = useAuthStore();
  const online = ref(
    typeof navigator === 'undefined' ? true : navigator.onLine,
  );
  const queue = ref<OfflineQueueItem[]>([]);
  const syncing = ref(false);
  const lastMessage = ref('');

  const pendingCount = computed(() => queue.value.length);
  const storageKey = computed(() => {
    const operator = auth.operator;
    if (!operator) return '';
    return `aiep_child_offline_${operator.tenantId}_${operator.userId}`;
  });

  function persist(): void {
    if (storageKey.value) {
      writeQueue(storageKey.value, queue.value);
    }
  }

  function loadQueue(): void {
    queue.value = storageKey.value ? readQueue(storageKey.value) : [];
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
    persist();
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
    for (let index = 0; index < snapshot.length; index += 1) {
      const item = snapshot[index];
      if (!item) continue;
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
        if (error instanceof ApiError && !error.isNetwork && error.code !== 0) {
          dropped += 1;
          continue;
        }
        kept.push(item);
      }
    }
    queue.value = kept;
    persist();
    syncing.value = false;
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
    return { dropped, synced };
  }

  return {
    enqueueAssessItem,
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
