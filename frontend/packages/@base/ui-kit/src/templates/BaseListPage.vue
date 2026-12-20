<script setup lang="ts">
/**
 * BaseListPage —— 普通列表页模板(对应 ui-spec 04 章·标准页面结构 C)
 *
 * 无查询区场景:顶部辅助信息(extra)+ 列表 + 分页。
 * 列表项为白底卡片行(标题 + 描述 + 右侧操作位),间距 16px;
 * item 作用域插槽可整体覆盖行内容,item-actions 只覆盖右侧操作区。
 */
import type { BaseListPageProps } from './types';

import { Spin } from 'ant-design-vue';

import BasePage from '../components/BasePage.vue';

defineOptions({ name: 'BaseListPage' });

withDefaults(defineProps<BaseListPageProps>(), {
  loading: false,
  items: () => [],
});

defineSlots<{
  /** 标题区右侧操作位(页面级主操作) */
  extra?: () => unknown;
  /** 列表项整行(作用域插槽,覆盖默认行布局) */
  item?: (props: { index: number; item: any }) => unknown;
  /** 列表项右侧操作区(默认行布局内生效) */
  'item-actions'?: (props: { index: number; item: any }) => unknown;
  /** 底部分页区 */
  pagination?: () => unknown;
}>();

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
      <div class="base-list-page">
        <div
          v-for="(item, index) in items"
          :key="itemKey(item, index)"
          class="base-list-page__item"
        >
          <slot name="item" :item="item" :index="index">
            <div class="base-list-page__item-main">
              <div class="base-list-page__item-title">{{ item.title }}</div>
              <div v-if="item.description" class="base-list-page__item-desc">
                {{ item.description }}
              </div>
            </div>
            <div
              v-if="$slots['item-actions']"
              class="base-list-page__item-actions"
            >
              <slot name="item-actions" :item="item" :index="index"></slot>
            </div>
          </slot>
        </div>
      </div>

      <div v-if="$slots.pagination" class="base-list-page__pagination">
        <slot name="pagination"></slot>
      </div>
    </Spin>
  </BasePage>
</template>
