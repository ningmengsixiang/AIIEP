<script lang="ts" setup>
import type { ChildTask, ChildTasks } from '#/api/child';

import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import { getChildTasksApi } from '#/api/child';
import { ApiError } from '#/api/request';
import BigButton from '#/components/BigButton.vue';
import OfflineBanner from '#/components/OfflineBanner.vue';
import TaskCard from '#/components/TaskCard.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { TASKS_CACHE_KEY, TASKS_LOCAL_PREFIX } from '#/utils/storage';

defineOptions({ name: 'TaskHomeView' });

const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const tasks = ref<ChildTask[]>([]);
const loading = ref(true);
const errorMessage = ref('');
const selectedTask = ref<ChildTask | null>(null);
const confirmVisible = ref(false);

function localCacheKey(): string {
  const operator = auth.operator;
  if (!operator) return '';
  return `${TASKS_LOCAL_PREFIX}${operator.tenantId}_${operator.userId}`;
}

function parseTasks(raw: null | string): ChildTasks | null {
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw) as Partial<ChildTasks>;
    if (!parsed || !Array.isArray(parsed.tasks) || !parsed.operator) {
      return null;
    }
    return parsed as ChildTasks;
  } catch {
    return null;
  }
}

function cacheTasks(data: ChildTasks): void {
  try {
    const serialized = JSON.stringify(data);
    sessionStorage.setItem(TASKS_CACHE_KEY, serialized);
    const key = localCacheKey();
    if (key) {
      localStorage.setItem(key, serialized);
    }
  } catch {
    // ignore
  }
}

function readCachedTasks(): ChildTasks | null {
  try {
    const fromSession = parseTasks(sessionStorage.getItem(TASKS_CACHE_KEY));
    if (fromSession) return fromSession;
    const key = localCacheKey();
    return key ? parseTasks(localStorage.getItem(key)) : null;
  } catch {
    return null;
  }
}

async function fetchTasks(): Promise<void> {
  loading.value = true;
  errorMessage.value = '';
  offline.loadQueue();
  try {
    const data = await getChildTasksApi();
    tasks.value = data.tasks ?? [];
    cacheTasks({ operator: data.operator, tasks: tasks.value });
    offline.setOnline(true);
    if (offline.pendingCount > 0) {
      void offline.syncPending();
    }
  } catch (error) {
    if (error instanceof ApiError && error.isNetwork) {
      offline.setOnline(false);
      const cached = readCachedTasks();
      if (cached) {
        tasks.value = cached.tasks;
        errorMessage.value = '现在没有网络，先显示上次的任务';
      } else {
        tasks.value = [];
        errorMessage.value = '现在没有网络，联网后再看看今天的任务';
      }
    } else if (error instanceof ApiError && error.code !== 401) {
      errorMessage.value = error.message;
    }
  } finally {
    loading.value = false;
  }
}

function onStartTask(task: ChildTask): void {
  selectedTask.value = task;
  confirmVisible.value = true;
}

function closeConfirm(): void {
  confirmVisible.value = false;
}

async function confirmStart(): Promise<void> {
  const task = selectedTask.value;
  if (!task) return;
  if (task.taskType === 'assess' && task.status === '0') {
    confirmVisible.value = false;
    errorMessage.value = '老师还没开始这项任务，请稍微等一下';
    return;
  }
  confirmVisible.value = false;
  if (task.taskType === 'train') {
    await router.push({
      name: 'train-prepare',
      params: { planItemId: String(task.planItemId ?? task.id) },
    });
    return;
  }
  await router.push({ name: 'assess', params: { id: String(task.id) } });
}

onMounted(() => {
  void fetchTasks();
});
</script>

<template>
  <main class="home-page child-page">
    <header class="home-head">
      <div class="home-brand">
        <div class="home-brand__logo" aria-hidden="true">
          <span class="home-brand__cloud"></span>
        </div>
        <div>
          <p class="home-brand__eyebrow">
            {{ auth.tenantName || '云端同行 · 儿童端' }}
          </p>
          <h1 class="home-brand__title">
            你好，{{ auth.operator?.name || '老师' }}
          </h1>
        </div>
      </div>
      <div class="home-actions">
        <RouterLink class="child-icon-button" to="/offline">
          待同步
          <span v-if="offline.pendingCount > 0" class="home-badge">
            {{ offline.pendingCount }}
          </span>
        </RouterLink>
        <RouterLink class="child-icon-button" to="/settings"> 设置 </RouterLink>
      </div>
    </header>

    <OfflineBanner
      :online="offline.online"
      :pending-count="offline.pendingCount"
    />

    <p class="home-lead">
      {{
        tasks.length > 0
          ? `今天有 ${tasks.length} 个小任务，老师会一直陪着你。`
          : '今天的小任务都在这里，准备好了就开始吧。'
      }}
    </p>

    <div v-if="loading" class="home-state glass-panel">
      <span class="home-state__dot" aria-hidden="true"></span>
      正在看看今天的任务…
    </div>

    <div v-else-if="tasks.length === 0" class="home-empty glass-panel">
      <div class="home-empty__cloud" aria-hidden="true">☁</div>
      <h2 class="home-empty__title">现在没有待开始的任务</h2>
      <p class="home-empty__text">
        {{ errorMessage || '先休息一下吧，老师安排好后就会出现在这里。' }}
      </p>
      <BigButton tone="soft" @click="fetchTasks">再看一看</BigButton>
    </div>

    <template v-else>
      <p v-if="errorMessage" class="home-notice" role="status">
        {{ errorMessage }}
      </p>
      <section class="task-grid" aria-label="今日任务">
        <TaskCard
          v-for="task in tasks"
          :key="String(task.id)"
          :task="task"
          @start="onStartTask"
        />
      </section>
    </template>

    <p class="home-foot">慢慢来，每一步都算数。</p>

    <div
      v-if="confirmVisible && selectedTask"
      aria-modal="true"
      class="confirm-mask"
      role="dialog"
      @click.self="closeConfirm"
    >
      <section class="confirm-card glass-panel">
        <span class="child-pill child-pill--lavender">开始前确认</span>
        <h2 class="confirm-card__title">是{{ selectedTask.childName }}吗？</h2>
        <p class="confirm-card__text">
          开始后老师会在旁边陪你，慢慢来，不着急。
        </p>
        <p class="confirm-card__task">
          {{ selectedTask.title }} · 约 {{ selectedTask.minutes }} 分钟
        </p>
        <div class="confirm-card__actions">
          <BigButton tone="ghost" @click="closeConfirm">再等一下</BigButton>
          <BigButton @click="confirmStart">是的，开始</BigButton>
        </div>
      </section>
    </div>
  </main>
</template>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
}

.home-head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.home-brand {
  display: flex;
  gap: var(--space-4);
  align-items: center;
}

.home-brand__logo {
  position: relative;
  flex: 0 0 auto;
  width: 72px;
  height: 72px;
  background: var(--cloud);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-soft);
}

.home-brand__cloud {
  position: absolute;
  top: 32px;
  left: 15px;
  width: 42px;
  height: 18px;
  background: var(--aiep-purple-200);
  border-radius: var(--radius-pill);
}

.home-brand__cloud::before,
.home-brand__cloud::after {
  position: absolute;
  display: block;
  content: '';
  background: var(--aiep-purple-200);
  border-radius: 50%;
}

.home-brand__cloud::before {
  top: -12px;
  left: 8px;
  width: 22px;
  height: 22px;
}

.home-brand__cloud::after {
  top: -8px;
  right: 5px;
  width: 16px;
  height: 16px;
}

.home-brand__eyebrow {
  margin: 0 0 var(--space-1);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-500);
}

.home-brand__title {
  margin: 0;
  font-size: 30px;
  line-height: 1.2;
  color: var(--ink-700);
}

.home-actions {
  display: flex;
  gap: var(--space-3);
  align-items: center;
}

.home-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  height: 26px;
  padding: 0 var(--space-1);
  margin-left: var(--space-2);
  font-size: 14px;
  font-weight: 700;
  color: var(--bg-white);
  background: var(--state-coral);
  border-radius: var(--radius-pill);
}

.home-lead {
  margin: 0 0 var(--space-5);
  font-size: 19px;
  color: var(--ink-500);
}

.home-state {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
  padding: var(--space-12) var(--space-6);
  font-size: 18px;
  color: var(--ink-500);
}

.home-state__dot {
  width: 12px;
  height: 12px;
  background: var(--aiep-purple-400);
  border-radius: 50%;
  animation: pulse 1s var(--ease-soft) infinite alternate;
}

.home-empty {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-10) var(--space-6);
  text-align: center;
}

.home-empty__cloud {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 88px;
  height: 88px;
  font-size: 46px;
  color: var(--aiep-purple-500);
  background: var(--aiep-purple-100);
  border-radius: 50%;
}

.home-empty__title {
  margin: 0;
  font-size: 26px;
  color: var(--ink-700);
}

.home-empty__text {
  max-width: 440px;
  margin: 0;
  font-size: 17px;
  line-height: 1.6;
  color: var(--ink-500);
}

.home-notice {
  padding: var(--space-3) var(--space-4);
  margin: 0 0 var(--space-4);
  font-size: 15px;
  color: var(--state-coral);
  background: var(--state-coral-bg);
  border-radius: var(--radius-md);
}

.task-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--space-5);
}

.home-foot {
  margin: var(--space-8) 0 0;
  font-size: 15px;
  color: var(--ink-500);
  text-align: center;
}

.confirm-mask {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-5);
  background: var(--state-muted);
  opacity: 0.98;
}

.confirm-card {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  width: min(520px, 100%);
  padding: var(--space-8);
  text-align: center;
}

.confirm-card__title {
  margin: var(--space-4) 0 var(--space-2);
  font-size: 32px;
  line-height: 1.25;
  color: var(--ink-700);
}

.confirm-card__text {
  margin: 0;
  font-size: 19px;
  line-height: 1.6;
  color: var(--ink-500);
}

.confirm-card__task {
  padding: var(--space-2) var(--space-4);
  margin: var(--space-4) 0 var(--space-6);
  font-size: 16px;
  font-weight: 700;
  color: var(--aiep-purple-700);
  background: var(--aiep-purple-100);
  border-radius: var(--radius-pill);
}

.confirm-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  justify-content: center;
}

@keyframes pulse {
  from {
    opacity: 0.35;
    transform: scale(0.8);
  }

  to {
    opacity: 1;
    transform: scale(1.2);
  }
}

@media (max-width: 720px) {
  .home-brand__title {
    font-size: 24px;
  }

  .task-grid {
    grid-template-columns: 1fr;
  }
}
</style>
