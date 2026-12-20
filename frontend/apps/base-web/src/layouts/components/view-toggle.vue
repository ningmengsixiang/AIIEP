<script lang="ts" setup>
import { computed } from 'vue';

import { preferences, updatePreferences } from '@vben/preferences';

/**
 * 侧栏 / 顶栏 视图切换(app-design 工作台):
 * 侧栏 = header-sidebar-nav(悬浮顶栏 + 卡片侧边栏)
 * 顶栏 = header-nav(菜单移入顶栏,隐藏侧边栏)
 */
type ViewMode = 'side' | 'top';

const current = computed<ViewMode>(() =>
  preferences.app.layout === 'header-nav' ? 'top' : 'side',
);

function switchTo(mode: ViewMode) {
  if (mode === current.value) return;
  updatePreferences({
    app: { layout: mode === 'top' ? 'header-nav' : 'header-sidebar-nav' },
  });
}
</script>

<template>
  <div class="base-view-toggle mr-2 hidden lg:flex">
    <button
      type="button"
      :class="{ active: current === 'side' }"
      @click="switchTo('side')"
    >
      侧栏
    </button>
    <button
      type="button"
      :class="{ active: current === 'top' }"
      @click="switchTo('top')"
    >
      顶栏
    </button>
  </div>
</template>

<style scoped>
.base-view-toggle {
  align-items: center;
  padding: 4px;
  background: var(--base-neutral-100);
  border-radius: 999px;
}

.base-view-toggle button {
  padding: 6px 18px;
  font-size: 13px;
  font-weight: 600;
  color: var(--base-muted);
  white-space: nowrap;
  cursor: pointer;
  background: transparent;
  border: none;
  border-radius: 999px;
  transition: all 0.2s;
}

.base-view-toggle button.active {
  color: #fff;
  background: linear-gradient(
    135deg,
    var(--base-primary-500),
    var(--base-primary-600)
  );
  box-shadow: 0 4px 10px rgb(47 111 209 / 30%);
}
</style>
