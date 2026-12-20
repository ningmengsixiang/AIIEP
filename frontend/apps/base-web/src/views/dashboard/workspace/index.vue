<script lang="ts" setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';

import { useUserStore } from '@vben/stores';

import { Button } from 'ant-design-vue';

defineOptions({ name: 'Workbench' });

const router = useRouter();
const userStore = useUserStore();

const greeting = computed(() => {
  const hour = new Date().getHours();
  if (hour < 6) return '夜深了';
  if (hour < 9) return '早上好';
  if (hour < 12) return '上午好';
  if (hour < 14) return '中午好';
  if (hour < 18) return '下午好';
  return '晚上好';
});

const realName = computed(
  () => userStore.userInfo?.realName || userStore.userInfo?.username || '用户',
);

const quickActions = [
  { label: '用户管理', to: '/system/user' },
  { label: '角色管理', to: '/system/role' },
  { label: '菜单管理', to: '/system/menu' },
  { label: '字典管理', to: '/system/dict' },
];

function go(path: string) {
  router.push(path);
}
</script>

<template>
  <div class="workbench">
    <div class="card welcome-card">
      <div class="welcome-title">{{ greeting }}，{{ realName }}</div>
      <div class="welcome-sub">
        欢迎使用后台管理平台，请从左侧菜单或下方快捷入口开始。
      </div>
    </div>

    <div class="card quick-card">
      <span class="card-title">快捷操作</span>
      <Button
        v-for="action in quickActions"
        :key="action.label"
        size="middle"
        @click="go(action.to)"
      >
        {{ action.label }}
      </Button>
    </div>
  </div>
</template>

<style scoped>
.workbench {
  padding: 20px 24px 24px;
}

.card {
  padding: 16px 20px;
  background: #fff;
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg, 16px);
  box-shadow: var(--base-shadow-sm);
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--base-neutral-800, #1e293b);
}

.welcome-card {
  margin-bottom: 16px;
}

.welcome-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--base-neutral-800, #1e293b);
}

.welcome-sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--base-neutral-500, #64748b);
}

.quick-card {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.quick-card .card-title {
  margin-right: 6px;
}
</style>
