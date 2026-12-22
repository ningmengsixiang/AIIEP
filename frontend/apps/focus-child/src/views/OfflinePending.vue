<script lang="ts" setup>
import type { OfflineQueueItem } from '#/utils/offlineQueue';

import { computed, onMounted } from 'vue';

import BigButton from '#/components/BigButton.vue';
import { useOfflineStore } from '#/stores/offline';
import { formatDuration } from '#/utils/train';

defineOptions({ name: 'OfflinePendingView' });

const offline = useOfflineStore();
const items = computed(() => offline.queue);

function formatTime(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  return date.toLocaleString('zh-CN', {
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    month: '2-digit',
  });
}

function itemKindLabel(item: OfflineQueueItem): string {
  if (item.kind === 'assessItem') return '评估记录';
  return item.payload.status === '1' ? '训练场次 · 完成' : '训练中止';
}

function itemTitle(item: OfflineQueueItem): string {
  if (item.kind === 'assessItem') {
    return item.payload.taskName || '评估小任务';
  }
  const child = item.payload.childName ? `${item.payload.childName} · ` : '';
  return `${child}${item.payload.title || '训练小关卡'}`;
}

function itemMeta(item: OfflineQueueItem): string {
  if (item.kind === 'assessItem') {
    return '等联网后同步';
  }
  const payload = item.payload;
  const rawDuration = Math.max(
    0,
    Math.round(
      (new Date(payload.endTime.replace(' ', 'T')).getTime() -
        new Date(payload.startTime.replace(' ', 'T')).getTime()) /
        1000,
    ),
  );
  return Number.isFinite(rawDuration) && rawDuration > 0
    ? `练习了 ${formatDuration(rawDuration)}`
    : '等联网后同步';
}

async function syncNow(): Promise<void> {
  await offline.syncPending();
}

onMounted(() => {
  offline.loadQueue();
  void offline.hydrateQueue();
});
</script>

<template>
  <main class="offline-page child-page">
    <header class="offline-head">
      <RouterLink class="child-icon-button" to="/"> ← 回到任务 </RouterLink>
      <h1 class="offline-title">待同步记录</h1>
      <span class="offline-head__spacer"></span>
    </header>

    <section class="offline-panel glass-panel">
      <div class="offline-panel__top">
        <div>
          <p class="offline-panel__eyebrow">本机离线队列</p>
          <h2 class="offline-panel__title">
            还有 {{ offline.pendingCount }} 项等你同步
          </h2>
        </div>
        <BigButton
          :disabled="
            offline.syncing || offline.pendingCount === 0 || !offline.online
          "
          tone="soft"
          @click="syncNow"
        >
          {{ offline.syncing ? '正在同步…' : '现在同步' }}
        </BigButton>
      </div>

      <p class="offline-panel__hint">
        没有网络时点选的评估表现和完成的训练场次会先记在本机（离线队列），
        联网后会自动同步到系统；如果老师换了账号，请换回原来的账号再同步。
      </p>

      <p v-if="!offline.online" class="offline-panel__message" role="status">
        现在没有网络，联网后会自动同步
      </p>
      <p
        v-else-if="offline.lastMessage"
        class="offline-panel__message"
        role="status"
      >
        {{ offline.lastMessage }}
      </p>

      <div v-if="items.length === 0" class="offline-empty">
        <div class="offline-empty__mark" aria-hidden="true">☁</div>
        <p class="offline-empty__title">现在没有待同步的记录</p>
        <p class="offline-empty__text">
          所有记录都已经同步好了，可以放心回到任务。
        </p>
        <RouterLink class="child-icon-button" to="/"> 回到任务 </RouterLink>
      </div>

      <ul v-else class="offline-list">
        <li v-for="item in items" :key="item.id" class="offline-item">
          <div class="offline-item__main">
            <span
              :class="
                item.kind === 'trainSession'
                  ? 'child-pill--peach'
                  : 'child-pill--lavender'
              "
              class="child-pill"
            >
              {{ itemKindLabel(item) }}
            </span>
            <span class="offline-item__name">{{ itemTitle(item) }}</span>
          </div>
          <div class="offline-item__meta">
            <span>{{ formatTime(item.createdAt) }}</span>
            <span>{{ itemMeta(item) }}</span>
          </div>
        </li>
      </ul>
    </section>
  </main>
</template>

<style scoped>
.offline-page {
  width: min(760px, 100%);
}

.offline-head {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-5);
}

.offline-title {
  margin: 0;
  font-size: 30px;
  color: var(--ink-700);
}

.offline-head__spacer {
  width: var(--tap-child-lg);
}

.offline-panel {
  box-sizing: border-box;
  padding: var(--space-8);
}

.offline-panel__top {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
}

.offline-panel__eyebrow {
  margin: 0 0 var(--space-1);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-500);
}

.offline-panel__title {
  margin: 0;
  font-size: 26px;
  color: var(--ink-700);
}

.offline-panel__hint {
  margin: var(--space-4) 0 0;
  font-size: 16px;
  line-height: 1.65;
  color: var(--ink-500);
}

.offline-panel__message {
  padding: var(--space-3) var(--space-4);
  margin: var(--space-4) 0 0;
  font-size: 15px;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-md);
}

.offline-empty {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-10) var(--space-4) var(--space-4);
  text-align: center;
}

.offline-empty__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 84px;
  height: 84px;
  font-size: 42px;
  color: var(--aiep-purple-500);
  background: var(--aiep-purple-100);
  border-radius: 50%;
}

.offline-empty__title {
  margin: 0;
  font-size: 22px;
  color: var(--ink-700);
}

.offline-empty__text {
  margin: 0 0 var(--space-2);
  font-size: 16px;
  color: var(--ink-500);
}

.offline-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: 0;
  margin: var(--space-5) 0 0;
  list-style: none;
}

.offline-item {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  justify-content: space-between;
  padding: var(--space-4) var(--space-5);
  background: var(--sky-mist);
  border-radius: var(--radius-lg);
}

.offline-item__main {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
}

.offline-item__name {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-700);
}

.offline-item__meta {
  display: flex;
  gap: var(--space-3);
  font-size: 14px;
  color: var(--ink-500);
}

@media (max-width: 640px) {
  .offline-panel {
    padding: var(--space-5);
  }

  .offline-panel__title {
    font-size: 22px;
  }
}
</style>
