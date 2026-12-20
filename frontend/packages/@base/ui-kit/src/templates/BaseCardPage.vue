<script setup lang="ts">
/**
 * BaseCardPage —— 卡片页模板(对应 ui-spec 04 章·标准页面结构 B)
 *
 * CSS Grid 响应式栅格(默认 1/2/3/4 列,断点 640/1024/1280),
 * 卡片间距 24px、白底圆角 xl、hover 上浮 4px + 上浮阴影。
 * 卡片内容由 card 作用域插槽自定义;不传则渲染默认卡片(标题 + 描述)。
 */
import type { StyleValue } from 'vue';

import type { BaseCardPageProps } from './types';

import { computed } from 'vue';

import { Spin } from 'ant-design-vue';

import BasePage from '../components/BasePage.vue';

defineOptions({ name: 'BaseCardPage' });

const props = withDefaults(defineProps<BaseCardPageProps>(), {
  loading: false,
  items: () => [],
  cols: () => ({ xs: 1, sm: 2, lg: 3, xl: 4 }),
});

defineSlots<{
  /** 卡片内容(作用域插槽,覆盖默认卡片渲染) */
  card?: (props: { index: number; item: any }) => unknown;
  /** 标题区右侧操作位 */
  extra?: () => unknown;
  /** 底部分页区 */
  pagination?: () => unknown;
}>();

/** 列数 → CSS 变量,栅格媒体查询消费(见 styles/components.css) */
const gridStyle = computed(
  () =>
    ({
      '--base-card-cols-xs': String(props.cols.xs),
      '--base-card-cols-sm': String(props.cols.sm),
      '--base-card-cols-lg': String(props.cols.lg),
      '--base-card-cols-xl': String(props.cols.xl),
    }) as StyleValue,
);

/** v-for key:优先业务 id,回落索引 */
function itemKey(item: Record<string, any>, index: number) {
  return item.id ?? index;
}
</script>

<template>
  <BasePage>
    <template v-if="$slots.extra" #extra>
      <slot name="extra"></slot>
    </template>

    <Spin :spinning="loading">
      <div class="base-card-page__grid" :style="gridStyle">
        <div
          v-for="(item, index) in items"
          :key="itemKey(item, index)"
          class="base-card-page__cell"
        >
          <slot name="card" :item="item" :index="index">
            <div class="base-card-page__card">
              <div class="base-card-page__card-title">{{ item.title }}</div>
              <div v-if="item.description" class="base-card-page__card-desc">
                {{ item.description }}
              </div>
            </div>
          </slot>
        </div>
      </div>

      <div v-if="$slots.pagination" class="base-card-page__pagination">
        <slot name="pagination"></slot>
      </div>
    </Spin>
  </BasePage>
</template>
