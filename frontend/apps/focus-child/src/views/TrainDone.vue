<script lang="ts" setup>
import type { TrainResultSummary } from '#/utils/train';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import BigButton from '#/components/BigButton.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { speak } from '#/utils/speech';
import { formatDuration, readTrainResult, trainResultKey } from '#/utils/train';

defineOptions({ name: 'TrainDoneView' });

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const planItemId = computed(() => String(route.params.planItemId ?? ''));
const result = ref<null | TrainResultSummary>(null);
const ready = ref(false);

const completed = computed(() => result.value?.status === '1');
const titleText = computed(() =>
  completed.value ? '太棒啦，今天的训练完成啦！' : '休息一会儿也很好',
);
const subtitleText = computed(() =>
  completed.value
    ? `${result.value?.childName || '你'}今天很专注，老师为你感到高兴。`
    : `${result.value?.childName || '你'}今天先练到这里，老师会一直陪着你。`,
);
const percentText = computed(() => {
  if (!result.value) return '0%';
  return `${Math.round(result.value.completion * 100)}%`;
});

function loadResult(): void {
  const key = trainResultKey(
    auth.operator?.tenantId || auth.tenantId || '',
    String(auth.operator?.userId ?? ''),
    planItemId.value,
  );
  result.value = readTrainResult(key);
  ready.value = true;
  if (!result.value) {
    void router.replace({ name: 'home' });
    return;
  }
  speak(
    completed.value
      ? '太棒啦，今天的训练完成啦！'
      : '休息一会儿也很好，老师会一直陪着你。',
  );
}

function backHome(): void {
  void router.push({ name: 'home' });
}

function goOffline(): void {
  void router.push({ name: 'offline' });
}

onMounted(() => {
  offline.loadQueue();
  loadResult();
});
</script>

<template>
  <main class="done-page child-page">
    <div v-if="!ready || !result" class="done-loading">
      正在整理今天的小记录…
    </div>
    <template v-else>
      <section class="done-card glass-panel">
        <div class="done-card__badge" aria-hidden="true">
          {{ completed ? '🌟' : '☁' }}
        </div>
        <span class="child-pill child-pill--lavender">
          {{ result.childName }} · {{ result.title }}
        </span>
        <h1 class="done-card__title">{{ titleText }}</h1>
        <p class="done-card__sub">{{ subtitleText }}</p>

        <div class="done-stats">
          <div class="done-stat">
            <p class="done-stat__label">练习时间</p>
            <p class="done-stat__value">
              {{ formatDuration(result.durationSec) }}
            </p>
          </div>
          <div class="done-stat">
            <p class="done-stat__label">完成小轮次</p>
            <p class="done-stat__value">
              {{ result.rounds }} / {{ result.totalRounds }} 轮
            </p>
          </div>
          <div class="done-stat">
            <p class="done-stat__label">
              {{ completed ? '完成的进度' : '已经做了' }}
            </p>
            <p class="done-stat__value">{{ percentText }}</p>
          </div>
        </div>

        <p v-if="result.abortReason" class="done-card__reason">
          今天先休息的原因：{{ result.abortReason }}
        </p>

        <div v-if="result.queued" class="done-queue" role="status">
          <span class="child-pill child-pill--peach">已记在本机</span>
          <span>
            现在没有网络，联网后会自动同步，老师也能看到今天的小记录。
          </span>
        </div>

        <div class="done-actions">
          <BigButton @click="backHome">回到任务</BigButton>
          <BigButton v-if="result.queued" tone="soft" @click="goOffline">
            看看待同步
          </BigButton>
        </div>
      </section>
      <p class="done-foot">每一次认真尝试，都值得被记住。</p>
    </template>
  </main>
</template>

<style scoped>
.done-page {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  align-items: center;
  justify-content: center;
  width: min(860px, 100%);
}

.done-loading {
  padding: var(--space-12);
  font-size: 19px;
  color: var(--ink-500);
}

.done-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  align-items: center;
  width: 100%;
  padding: var(--space-10) var(--space-8);
  text-align: center;
}

.done-card__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 104px;
  height: 104px;
  font-size: 56px;
  background: var(--block-cream);
  border-radius: 50%;
  box-shadow: var(--shadow-soft);
}

.done-card__title {
  margin: var(--space-2) 0 0;
  font-size: 36px;
  line-height: 1.25;
  color: var(--ink-700);
}

.done-card__sub {
  max-width: 560px;
  margin: 0;
  font-size: 19px;
  line-height: 1.6;
  color: var(--ink-500);
}

.done-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
  width: 100%;
  margin-top: var(--space-3);
}

.done-stat {
  padding: var(--space-4);
  background: var(--sky-mist);
  border-radius: var(--radius-lg);
}

.done-stat__label {
  margin: 0 0 var(--space-1);
  font-size: 14px;
  color: var(--ink-500);
}

.done-stat__value {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--ink-700);
}

.done-card__reason {
  padding: var(--space-2) var(--space-4);
  margin: 0;
  font-size: 15px;
  color: var(--ink-500);
  background: var(--sky-mist);
  border-radius: var(--radius-pill);
}

.done-queue {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
  padding: var(--space-3) var(--space-5);
  margin-top: var(--space-2);
  font-size: 15px;
  color: var(--state-warn);
  background: var(--state-warn-bg);
  border-radius: var(--radius-lg);
}

.done-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  justify-content: center;
  margin-top: var(--space-4);
}

.done-foot {
  margin: 0;
  font-size: 15px;
  color: var(--ink-500);
  text-align: center;
}

@media (max-width: 720px) {
  .done-card {
    padding: var(--space-6) var(--space-4);
  }

  .done-card__title {
    font-size: 28px;
  }

  .done-stats {
    grid-template-columns: 1fr;
  }
}
</style>
