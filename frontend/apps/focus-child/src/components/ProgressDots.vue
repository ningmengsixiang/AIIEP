<script lang="ts" setup>
import { computed } from 'vue';

defineOptions({ name: 'ProgressDots' });

const props = withDefaults(
  defineProps<{
    current: number;
    recordStates?: boolean[];
    total: number;
  }>(),
  { recordStates: () => [] },
);

const dots = computed(() =>
  Array.from({ length: Math.max(props.total, 1) }, (_, index) => ({
    index,
    isCurrent: index === props.current,
    isRecorded: props.recordStates[index] ?? false,
  })),
);
</script>

<template>
  <div
    :aria-label="`任务进度：第 ${current + 1} 项，共 ${total} 项`"
    class="progress-dots"
    role="img"
  >
    <span
      v-for="dot in dots"
      :key="dot.index"
      class="progress-dots__dot"
      :class="[
        {
          'progress-dots__dot--current': dot.isCurrent,
          'progress-dots__dot--recorded': dot.isRecorded,
        },
      ]"
    ></span>
  </div>
</template>

<style scoped>
.progress-dots {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
  justify-content: center;
}

.progress-dots__dot {
  display: block;
  width: 16px;
  height: 16px;
  background: var(--line-cool);
  border: 2px solid var(--glass-border);
  border-radius: 50%;
  transition: transform var(--dur-fast) var(--ease-bounce);
}

.progress-dots__dot--recorded {
  background: var(--sem-ok);
}

.progress-dots__dot--current {
  background: var(--aiep-purple-500);
  box-shadow: var(--focus-ring);
  transform: scale(1.35);
}
</style>
