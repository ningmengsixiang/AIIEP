<script lang="ts" setup>
import type { ChildTask } from '#/api/child';

import { computed } from 'vue';

import BigButton from '#/components/BigButton.vue';

defineOptions({ name: 'TaskCard' });

const props = defineProps<{
  task: ChildTask;
}>();

const emit = defineEmits<{
  start: [task: ChildTask];
}>();

const isTrain = computed(() => props.task.taskType === 'train');

const accentClass = computed(() => {
  if (isTrain.value) return 'task-card--mint';
  if (props.task.assessType === '2') return 'task-card--peach';
  if (props.task.assessType === '3') return 'task-card--lavender';
  return 'task-card--sky';
});

const statusLabel = computed(() => {
  if (isTrain.value) return '可以开始训练啦';
  return props.task.status === '0' ? '等待老师开始' : '可以开始啦';
});

const kickerText = computed(() =>
  isTrain.value ? '今天的训练' : '今天的陪练',
);

const badgeText = computed(() =>
  isTrain.value ? '训练小关卡' : props.task.title,
);

const buttonText = computed(() => (isTrain.value ? '开始训练' : '开始陪练'));

function handleStart(): void {
  emit('start', props.task);
}
</script>

<template>
  <article class="task-card" :class="accentClass">
    <div class="task-card__top">
      <span class="task-card__child">{{ task.childName }}</span>
      <span class="task-card__type">{{ badgeText }}</span>
    </div>
    <div class="task-card__body">
      <p class="task-card__kicker">{{ kickerText }}</p>
      <h2 class="task-card__title">{{ task.title }}</h2>
      <div class="task-card__meta">
        <span>约 {{ task.minutes }} 分钟</span>
        <span class="task-card__dot" aria-hidden="true">·</span>
        <span v-if="task.assessDate || task.levelCode">
          {{ task.assessDate || task.levelCode }}
        </span>
        <span
          v-if="task.assessDate || task.levelCode"
          class="task-card__dot"
          aria-hidden="true"
        >
          ·
        </span>
        <span>{{ statusLabel }}</span>
      </div>
    </div>
    <div class="task-card__foot">
      <span class="task-card__hint">老师会陪在旁边，慢慢来就好</span>
      <BigButton @click="handleStart">{{ buttonText }}</BigButton>
    </div>
  </article>
</template>

<style scoped>
.task-card {
  position: relative;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-6);
  overflow: hidden;
  background: var(--glass-bg);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-2xl);
  box-shadow: var(--shadow-card);
  backdrop-filter: var(--glass-blur);
  transition:
    transform var(--dur-base) var(--ease-soft),
    box-shadow var(--dur-base) var(--ease-soft);
}

.task-card::before {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  height: 8px;
  content: '';
  background: var(--block-sky);
}

.task-card--peach::before {
  background: var(--block-peach);
}

.task-card--lavender::before {
  background: var(--block-lavender);
}

.task-card--mint::before {
  background: var(--block-mint);
}

.task-card:hover {
  box-shadow: var(--shadow-lift);
  transform: translateY(-3px);
}

.task-card__top,
.task-card__foot,
.task-card__meta {
  display: flex;
  align-items: center;
}

.task-card__top {
  flex-wrap: wrap;
  gap: var(--space-2);
  justify-content: space-between;
}

.task-card__child {
  display: inline-flex;
  align-items: center;
  min-height: 40px;
  padding: 0 var(--space-4);
  font-size: 17px;
  font-weight: 700;
  color: var(--block-lavender-ink);
  background: var(--block-lavender);
  border-radius: var(--radius-pill);
}

.task-card__type {
  padding: var(--space-1) var(--space-3);
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-500);
  background: var(--sky-mist);
  border-radius: var(--radius-pill);
}

.task-card__body {
  flex: 1;
}

.task-card__kicker {
  margin: 0 0 var(--space-2);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-500);
  letter-spacing: 0.08em;
}

.task-card__title {
  margin: 0 0 var(--space-3);
  font-size: 30px;
  line-height: 1.25;
  color: var(--ink-700);
}

.task-card__meta {
  flex-wrap: wrap;
  gap: var(--space-2);
  font-size: 16px;
  color: var(--ink-500);
}

.task-card__dot {
  color: var(--ink-200);
}

.task-card__foot {
  flex-wrap: wrap;
  gap: var(--space-4);
  justify-content: space-between;
}

.task-card__hint {
  flex: 1;
  min-width: 160px;
  font-size: 15px;
  color: var(--ink-500);
}
</style>
