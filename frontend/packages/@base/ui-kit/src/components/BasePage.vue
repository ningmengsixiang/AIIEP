<script setup lang="ts">
/**
 * BasePage —— 标准页面容器(对应 ui-spec「内容区」章)
 *
 * 在 @vben/common-ui 的 Page 之上封装统一留白:
 * 内容区统一白底(由 @base/theme 的 main 卡片承载),不渲染页面标题;
 * extra 插槽仅承载统计胶囊等辅助信息,内容区四边距见 components.css。
 */
import type { BasePageProps } from './types';

import { provide } from 'vue';

import { Page } from '@vben/common-ui';

import { BASE_PAGE_CONTEXT } from './page-context';

defineOptions({ name: 'BasePage' });

withDefaults(defineProps<BasePageProps>(), {
  autoContentHeight: true,
});

defineSlots<{
  /** 页面主体内容 */
  default?: () => unknown;
  /** 顶部右侧辅助信息位(统计胶囊等,不渲染页面标题) */
  extra?: () => unknown;
  /** 底部固定操作区 */
  footer?: () => unknown;
}>();

provide(BASE_PAGE_CONTEXT, true);
</script>

<template>
  <Page
    :auto-content-height="autoContentHeight"
    content-class="base-page__content"
    header-class="base-page__header"
  >
    <template v-if="$slots.extra" #extra>
      <slot name="extra"></slot>
    </template>

    <slot></slot>

    <template v-if="$slots.footer" #footer>
      <slot name="footer"></slot>
    </template>
  </Page>
</template>
