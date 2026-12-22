<script lang="ts" setup>
interface TrainStageCard {
  id: number;
  symbol: string;
}

defineOptions({ name: 'TrainStage' });

defineProps<{
  cards: TrainStageCard[];
  disabled: boolean;
  feedback: string;
  feedbackTone: 'gentle' | 'good' | 'idle';
  highlightIndex: number;
  targetSymbol: string;
}>();

const emit = defineEmits<{
  pick: [index: number];
}>();

function pick(index: number): void {
  emit('pick', index);
}
</script>

<template>
  <section class="train-stage" aria-label="找一找小游戏">
    <div class="train-stage__prompt glass-panel">
      <p class="train-stage__hint">找到和下面一样的卡片，轻轻点一下</p>
      <div class="train-stage__target" aria-label="目标卡片">
        <span>{{ targetSymbol }}</span>
      </div>
    </div>

    <div class="train-stage__grid" role="group" aria-label="卡片区域">
      <button
        v-for="(card, index) in cards"
        :key="card.id"
        :aria-label="`第 ${index + 1} 张卡片 ${card.symbol}`"
        :class="[
          `train-stage__card--tone-${index % 6}`,
          {
            'train-stage__card--highlight': highlightIndex === index,
          },
        ]"
        :disabled="disabled"
        class="train-stage__card"
        type="button"
        @click="pick(index)"
      >
        <span class="train-stage__symbol" aria-hidden="true">
          {{ card.symbol }}
        </span>
      </button>
    </div>

    <p
      :class="`train-stage__feedback--${feedbackTone}`"
      aria-live="polite"
      class="train-stage__feedback"
      role="status"
    >
      {{ feedback || '慢慢看，找到一样的就点它' }}
    </p>
  </section>
</template>

<style scoped>
.train-stage {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  align-items: center;
}

.train-stage__prompt {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: center;
  width: min(680px, 100%);
  padding: var(--space-4) var(--space-5);
}

.train-stage__hint {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-700);
}

.train-stage__target {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 76px;
  height: 76px;
  font-size: 44px;
  background: var(--block-cream);
  border: 2px solid var(--glass-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-1);
}

.train-stage__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(96px, 148px));
  gap: var(--space-4);
  justify-content: center;
  width: min(560px, 100%);
}

.train-stage__card {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: var(--tap-child-lg);
  min-height: 108px;
  padding: var(--space-2);
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-1);
  transition:
    transform var(--dur-fast) var(--ease-soft),
    box-shadow var(--dur-fast) var(--ease-soft),
    border-color var(--dur-fast) var(--ease-soft);
}

.train-stage__card:hover:not(:disabled) {
  box-shadow: var(--shadow-lift);
  transform: translateY(-2px);
}

.train-stage__card:active:not(:disabled) {
  transform: scale(0.97);
}

.train-stage__card:disabled {
  cursor: default;
  opacity: 0.72;
}

.train-stage__card--tone-0 {
  background: var(--block-sky);
}

.train-stage__card--tone-1 {
  background: var(--block-lavender);
}

.train-stage__card--tone-2 {
  background: var(--block-peach);
}

.train-stage__card--tone-3 {
  background: var(--block-mint);
}

.train-stage__card--tone-4 {
  background: var(--block-cream);
}

.train-stage__card--tone-5 {
  background: var(--block-blush);
}

.train-stage__card--highlight {
  border-color: var(--brand-purple);
  box-shadow: var(--shadow-purple);
}

.train-stage__symbol {
  font-size: 50px;
  line-height: 1;
  user-select: none;
}

.train-stage__feedback {
  min-height: 36px;
  padding: var(--space-2) var(--space-5);
  margin: 0;
  font-size: 19px;
  font-weight: 700;
  border-radius: var(--radius-pill);
  transition:
    background var(--dur-base) var(--ease-soft),
    color var(--dur-base) var(--ease-soft);
}

.train-stage__feedback--idle {
  color: var(--ink-500);
  background: var(--glass-bg);
}

.train-stage__feedback--good {
  color: var(--state-ok);
  background: var(--state-ok-bg);
}

.train-stage__feedback--gentle {
  color: var(--state-info);
  background: var(--state-info-bg);
}

@media (max-width: 560px) {
  .train-stage__grid {
    grid-template-columns: repeat(3, minmax(80px, 1fr));
    gap: var(--space-3);
  }

  .train-stage__card {
    min-height: 92px;
  }

  .train-stage__symbol {
    font-size: 42px;
  }
}
</style>
