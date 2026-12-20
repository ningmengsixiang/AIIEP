<script setup lang="ts">
/**
 * BaseStatusTag —— 业务状态标签(对应 ui-spec 01 章功能色、08 章状态列)
 *
 * 两种取色模式:
 * - 语义模式(默认):只传文案,语义色回落 neutral 灰;也可显式传 semantic 指定语义档;
 *   取色走 var(--base-sem-*),渲染 sr-only 档名。
 * - 分类模式(传 tone):非语义多值字段(如首诊分类、任务类型、风险五色)
 *   按取值分色,同字段不同取值颜色必须不同;取色走 var(--base-tone-*)。
 * 淡底/描边均由 color-mix 从变量派生,组件内不出现裸色值;页面不写色表。
 *
 * 用法:`<BaseStatusTag text="待随访" />` → attention 琥珀;
 *      `<BaseStatusTag text="转诊上级" :tone="dictToneOf(triageDict, row.triageCode)" />`。
 */
import type { BaseStatusTagProps } from './types';

import { computed } from 'vue';

import {
  SEMANTIC_LABEL,
  SEMANTIC_VAR,
  semTintBorder,
  semTintFill,
  TONE_VAR,
} from '../tokens/status';

defineOptions({ name: 'BaseStatusTag' });

const props = withDefaults(defineProps<BaseStatusTagProps>(), {
  semantic: undefined,
  tone: undefined,
});

defineSlots<{
  /** 自定义标签内容(默认渲染 text) */
  default?: () => unknown;
}>();

/** 文案 → 语义:显式 semantic 优先,否则回落 neutral 灰 */
const derived = computed(() => props.semantic ?? ('neutral' as const));

/** 分类色优先(多值字段分色);主色一律 CSS 变量引用,支持主题覆盖 */
const resolved = computed(() =>
  props.tone
    ? `var(${TONE_VAR[props.tone]})`
    : `var(${SEMANTIC_VAR[derived.value]})`,
);

/** 变体名:分类色走 tone-*,语义色走语义档 */
const variant = computed(() =>
  props.tone ? `tone-${props.tone}` : derived.value,
);

/** 淡底与描边从同一个变量派生(color-mix) */
const tagStyle = computed(() => ({
  color: resolved.value,
  background: semTintFill(resolved.value),
  borderColor: semTintBorder(resolved.value),
}));

/** 颜色之外的第二通道:语义标签把档名给读屏;分类标签文案本身即含义,不重复播报 */
const srLabel = computed(() =>
  props.tone ? '' : SEMANTIC_LABEL[derived.value],
);
</script>

<template>
  <span
    class="base-status-tag"
    :class="`base-status-tag--${variant}`"
    :style="tagStyle"
    :data-semantic="tone ? undefined : derived"
    :data-tone="tone"
  >
    <span
      class="base-status-tag__dot"
      :style="{ background: resolved }"
      aria-hidden="true"
    ></span>
    <span v-if="srLabel" class="base-sr-only">{{ srLabel }}:</span>
    <!-- eslint-disable vue/html-closing-bracket-newline -- oxfmt 与该规则冲突,此写法用于消除行内空白 -->
    <span class="base-status-tag__text"
      ><slot>{{ text }}</slot></span
    >
    <!-- eslint-enable vue/html-closing-bracket-newline -->
  </span>
</template>
