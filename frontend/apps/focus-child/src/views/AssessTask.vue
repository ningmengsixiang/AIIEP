<script lang="ts" setup>
import type {
  ChildAssessDetail,
  ChildAssessItemPayload,
  ChildTaskItem,
} from '#/api/child';

import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { getChildAssessDetailApi, recordChildAssessItemApi } from '#/api/child';
import { ApiError } from '#/api/request';
import BigButton from '#/components/BigButton.vue';
import OfflineBanner from '#/components/OfflineBanner.vue';
import ProgressDots from '#/components/ProgressDots.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { isSpeechEnabled } from '#/utils/preferences';
import { speak, stopSpeaking } from '#/utils/speech';
import { ASSESS_CACHE_PREFIX } from '#/utils/storage';

defineOptions({ name: 'AssessTaskView' });

interface LevelOption {
  className: string;
  hint: string;
  label: string;
  level: string;
  symbol: string;
}

const LEVEL_OPTIONS: LevelOption[] = [
  {
    className: 'assess-option--one',
    hint: '独立完成',
    label: '我自己做到啦',
    level: '1',
    symbol: '☀',
  },
  {
    className: 'assess-option--two',
    hint: '提示下完成',
    label: '老师提示一下',
    level: '2',
    symbol: '☁',
  },
  {
    className: 'assess-option--three',
    hint: '需要再试试',
    label: '想再试一次',
    level: '3',
    symbol: '✦',
  },
];

const LEVEL_LABELS: Record<string, string> = {
  '1': '我自己做到啦',
  '2': '老师提示一下',
  '3': '想再试一次',
  '4': '先看一看',
};

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const assessmentId = computed(() => String(route.params.id ?? ''));
const detail = ref<ChildAssessDetail | null>(null);
const loading = ref(true);
const errorMessage = ref('');
const submitting = ref(false);
const saveMessage = ref('');
const justRecorded = ref('');
const currentIndex = ref(0);
const localLevels = ref<Record<string, string>>({});
const localPendingIds = ref<Record<string, boolean>>({});
const finished = ref(false);
const taskStartedAt = ref(Date.now());

const currentTask = computed<ChildTaskItem | null>(() => {
  const tasks = detail.value?.tasks ?? [];
  return tasks[currentIndex.value] ?? null;
});
const totalTasks = computed(() => detail.value?.tasks.length ?? 0);
const recordedCount = computed(
  () =>
    (detail.value?.tasks ?? []).filter((task) =>
      Boolean(localLevels.value[String(task.taskId)]),
    ).length,
);
const recordedStates = computed(() =>
  (detail.value?.tasks ?? []).map((task) =>
    Boolean(localLevels.value[String(task.taskId)]),
  ),
);
const currentLevel = computed(() => {
  const task = currentTask.value;
  return task ? (localLevels.value[String(task.taskId)] ?? '') : '';
});
const isCurrentPendingSync = computed(() => {
  const task = currentTask.value;
  return task ? Boolean(localPendingIds.value[String(task.taskId)]) : false;
});
const options = computed<LevelOption[]>(() => {
  const task = currentTask.value;
  if (!task) return [];
  const configured = (task.resultOptions ?? '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
  if (configured.length === 0) return LEVEL_OPTIONS;
  const filtered = LEVEL_OPTIONS.filter((option) =>
    configured.includes(option.level),
  );
  return filtered.length > 0 ? filtered : LEVEL_OPTIONS;
});

function cacheKey(): string {
  const userId = auth.operator?.userId ?? 'anon';
  return `${ASSESS_CACHE_PREFIX}${userId}_${assessmentId.value}`;
}

function cacheDetail(data: ChildAssessDetail): void {
  try {
    sessionStorage.setItem(cacheKey(), JSON.stringify(data));
  } catch {
    // ignore
  }
}

function readCachedDetail(): ChildAssessDetail | null {
  try {
    const raw = sessionStorage.getItem(cacheKey());
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<ChildAssessDetail>;
    if (
      !parsed ||
      !Array.isArray(parsed.tasks) ||
      !Array.isArray(parsed.records)
    ) {
      return null;
    }
    return parsed as ChildAssessDetail;
  } catch {
    return null;
  }
}

function rebuildLocalState(data: ChildAssessDetail): void {
  const levels: Record<string, string> = {};
  for (const record of data.records ?? []) {
    if (record.taskId !== undefined && record.taskId !== null) {
      levels[String(record.taskId)] = record.resultLevel;
    }
  }
  const pendingIds: Record<string, boolean> = {};
  for (const item of offline.pendingForAssessment(assessmentId.value)) {
    if (item.kind === 'assessItem') {
      const key = String(item.payload.taskId);
      levels[key] = item.payload.resultLevel;
      pendingIds[key] = true;
    }
  }
  localLevels.value = levels;
  localPendingIds.value = pendingIds;
  const tasks = data.tasks ?? [];
  const firstUnrecorded = tasks.findIndex(
    (task) => !levels[String(task.taskId)],
  );
  if (data.status === '1' && tasks.length > 0 && firstUnrecorded === -1) {
    currentIndex.value = tasks.length - 1;
    finished.value = true;
  } else if (firstUnrecorded === -1) {
    currentIndex.value = 0;
    finished.value = false;
  } else {
    currentIndex.value = firstUnrecorded;
    finished.value = false;
  }
  saveMessage.value = '';
  justRecorded.value = '';
}

async function loadDetail(showLoading = true): Promise<void> {
  if (showLoading) {
    loading.value = true;
  }
  errorMessage.value = '';
  offline.loadQueue();
  if (offline.online && offline.pendingCount > 0) {
    await offline.syncPending();
  }
  try {
    const data = await getChildAssessDetailApi(assessmentId.value);
    detail.value = data;
    cacheDetail(data);
    offline.setOnline(true);
    rebuildLocalState(data);
  } catch (error) {
    if (error instanceof ApiError && error.isNetwork) {
      offline.setOnline(false);
      const cached = readCachedDetail();
      if (cached) {
        detail.value = cached;
        rebuildLocalState(cached);
        errorMessage.value = '现在没有网络，先接着上次的进度';
      } else {
        errorMessage.value = '现在没有网络，联网后再继续这项任务';
      }
    } else if (error instanceof ApiError) {
      switch (error.code) {
        case 40_301: {
          errorMessage.value = '这项任务需要老师先确认同意书，请找老师帮帮忙';

          break;
        }
        case 40_303: {
          errorMessage.value =
            '这项任务不在当前老师的陪伴名单里，请换回自己的账号';

          break;
        }
        case 40_904: {
          errorMessage.value = '这项评估已经结束啦，谢谢你的认真参与';

          break;
        }
        default: {
          if (error.code !== 401) {
            errorMessage.value = error.message;
          }
        }
      }
    } else {
      errorMessage.value = '任务还没有加载出来，请稍后再试一次';
    }
  } finally {
    loading.value = false;
  }
}

function advanceAfterRecord(): void {
  const tasks = detail.value?.tasks ?? [];
  const nextIndex = tasks.findIndex(
    (task, index) =>
      index > currentIndex.value && !localLevels.value[String(task.taskId)],
  );
  if (nextIndex !== -1) {
    currentIndex.value = nextIndex;
    return;
  }
  const remainingIndex = tasks.findIndex(
    (task) => !localLevels.value[String(task.taskId)],
  );
  if (remainingIndex !== -1) {
    currentIndex.value = remainingIndex;
    return;
  }
  finished.value = true;
  stopSpeaking();
  speak('今天的评估小任务完成啦，谢谢你这么认真');
}

async function chooseLevel(level: string): Promise<void> {
  const task = currentTask.value;
  const data = detail.value;
  if (
    !task ||
    !data ||
    data.status !== '1' ||
    submitting.value ||
    finished.value
  ) {
    return;
  }
  submitting.value = true;
  saveMessage.value = '';
  const taskKey = String(task.taskId);
  const reactionMs = Math.max(
    0,
    Math.min(60_000, Date.now() - taskStartedAt.value),
  );
  const payload: ChildAssessItemPayload = {
    promptLevel: level === '2' ? '1' : '0',
    reactionMs,
    remark: '儿童端评估记录',
    resultLevel: level,
    rounds: 1,
    taskId: task.taskId,
  };
  try {
    const record = await recordChildAssessItemApi(assessmentId.value, payload);
    localLevels.value = {
      ...localLevels.value,
      [taskKey]: record.resultLevel || level,
    };
    const nextPending = { ...localPendingIds.value };
    delete nextPending[taskKey];
    localPendingIds.value = nextPending;
    offline.setOnline(true);
    justRecorded.value = `已经记下啦：${LEVEL_LABELS[level] ?? '已记录'}`;
    saveMessage.value = '';
    advanceAfterRecord();
  } catch (error) {
    if (error instanceof ApiError && error.isNetwork) {
      offline.setOnline(false);
      offline.enqueueAssessItem({
        assessmentId: assessmentId.value,
        reactionMs,
        resultLevel: level,
        rounds: 1,
        taskId: task.taskId,
        taskName: task.taskName,
      });
      localLevels.value = { ...localLevels.value, [taskKey]: level };
      localPendingIds.value = { ...localPendingIds.value, [taskKey]: true };
      justRecorded.value = `已经记下啦：${LEVEL_LABELS[level] ?? '已记录'}`;
      saveMessage.value = '已经先记在本机啦，联网后会自动同步';
      advanceAfterRecord();
    } else if (error instanceof ApiError && error.code === 40_904) {
      saveMessage.value = '这项评估已经结束啦，谢谢你的认真参与';
    } else if (error instanceof ApiError) {
      saveMessage.value = error.message || '这项还没有记上，请老师看一下';
    } else {
      saveMessage.value = '这项还没有记上，请再试一次';
    }
  } finally {
    submitting.value = false;
  }
}

function goPrev(): void {
  if (currentIndex.value <= 0 || submitting.value) return;
  finished.value = false;
  currentIndex.value -= 1;
}

function reviewRecords(): void {
  finished.value = false;
  currentIndex.value = 0;
}

async function goHome(): Promise<void> {
  stopSpeaking();
  await router.push({ name: 'home' });
}

function speakGuide(): void {
  const task = currentTask.value;
  if (!task) return;
  if (!isSpeechEnabled()) {
    saveMessage.value = '朗读现在是关着的，可以在设置里打开';
    return;
  }
  saveMessage.value = '';
  speak(task.guideText || task.taskName);
}

watch(
  () => currentTask.value?.taskId,
  (taskId, previousTaskId) => {
    if (taskId === previousTaskId) return;
    taskStartedAt.value = Date.now();
    justRecorded.value = '';
    saveMessage.value = '';
    if (finished.value) return;
    const task = currentTask.value;
    if (task && detail.value?.status === '1') {
      speak(task.guideText || task.taskName);
    }
  },
);

onMounted(() => {
  void loadDetail();
});

onBeforeUnmount(() => {
  stopSpeaking();
});
</script>

<template>
  <main class="assess-page child-page">
    <header class="assess-topbar">
      <button class="child-icon-button" type="button" @click="goHome">
        ← 回到任务
      </button>
      <div v-if="detail" class="assess-topbar__info">
        <span class="child-pill child-pill--lavender">
          {{ detail.childName }}
        </span>
        <span class="assess-topbar__title">{{ detail.title }}</span>
      </div>
      <button
        v-if="detail && currentTask && detail.status === '1'"
        class="child-icon-button"
        type="button"
        @click="speakGuide"
      >
        🔊 再听一遍
      </button>
      <span v-else class="assess-topbar__spacer"></span>
    </header>

    <OfflineBanner
      :online="offline.online"
      :pending-count="offline.pendingCount"
    />

    <div v-if="loading" class="assess-state glass-panel">
      <div class="assess-state__icon" aria-hidden="true">☁</div>
      <h2 class="assess-state__title">正在准备小任务…</h2>
      <p class="assess-state__text">老师就在旁边，马上就好。</p>
    </div>

    <div v-else-if="!detail" class="assess-state glass-panel">
      <div class="assess-state__icon" aria-hidden="true">☁</div>
      <h2 class="assess-state__title">任务还没有打开</h2>
      <p class="assess-state__text">
        {{ errorMessage || '请稍后再试一次，老师会陪着你。' }}
      </p>
      <div class="assess-state__actions">
        <BigButton @click="loadDetail()">再试一次</BigButton>
        <BigButton tone="ghost" @click="goHome">回到任务</BigButton>
      </div>
    </div>

    <template v-else>
      <p v-if="errorMessage && !finished" class="assess-notice" role="status">
        {{ errorMessage }}
      </p>

      <section v-if="detail.status !== '1'" class="assess-state glass-panel">
        <div class="assess-state__icon" aria-hidden="true">☁</div>
        <h2 class="assess-state__title">老师还没开始这项任务</h2>
        <p class="assess-state__text">
          请稍微等一会儿，老师打开后我们就可以开始啦。
        </p>
        <div class="assess-state__actions">
          <BigButton @click="loadDetail()">再看一看</BigButton>
          <BigButton tone="ghost" @click="goHome">回到任务</BigButton>
        </div>
      </section>

      <section v-else-if="totalTasks === 0" class="assess-state glass-panel">
        <div class="assess-state__icon" aria-hidden="true">☁</div>
        <h2 class="assess-state__title">老师还没有安排任务</h2>
        <p class="assess-state__text">先休息一下吧，老师准备好后会再叫你。</p>
        <BigButton tone="ghost" @click="goHome">回到任务</BigButton>
      </section>

      <section v-else-if="finished" class="assess-done glass-panel">
        <div class="assess-done__badge" aria-hidden="true">☁</div>
        <p class="assess-done__eyebrow">
          {{ detail.childName }} · {{ detail.title }}
        </p>
        <h1 class="assess-done__title">今天的评估小任务完成啦</h1>
        <p class="assess-done__text">
          谢谢你这么认真，老师已经看到你的努力啦。
        </p>
        <div class="assess-done__progress">
          <ProgressDots
            :current="currentIndex"
            :record-states="recordedStates"
            :total="totalTasks"
          />
          <span>已完成 {{ recordedCount }} / {{ totalTasks }} 项</span>
        </div>
        <div class="assess-done__actions">
          <BigButton @click="goHome">回到任务</BigButton>
          <BigButton tone="ghost" @click="reviewRecords">
            再看看记录
          </BigButton>
        </div>
      </section>

      <section v-else class="assess-stage">
        <div class="assess-progress glass-panel">
          <ProgressDots
            :current="currentIndex"
            :record-states="recordedStates"
            :total="totalTasks"
          />
          <span class="assess-progress__text">
            第 {{ currentIndex + 1 }} 项 / 共 {{ totalTasks }} 项
          </span>
        </div>

        <article v-if="currentTask" class="assess-card glass-panel">
          <div class="assess-card__meta">
            <span class="child-pill child-pill--mint">
              {{ currentTask.dimensionName }}
            </span>
            <span class="assess-card__task">{{ currentTask.taskName }}</span>
          </div>
          <h1 class="assess-card__guide">
            {{ currentTask.guideText || '我们一起看一看，慢慢选一选。' }}
          </h1>
          <p class="assess-card__hint">
            听完老师的话，选一个最像你刚才表现的小云朵吧。
          </p>
          <p v-if="justRecorded" class="assess-card__saved" role="status">
            {{ justRecorded }}
          </p>
          <div class="assess-options">
            <button
              v-for="option in options"
              :key="option.level"
              class="assess-option"
              :class="[
                option.className,
                {
                  'assess-option--pending':
                    currentLevel === option.level && isCurrentPendingSync,
                  'assess-option--selected': currentLevel === option.level,
                },
              ]"
              :disabled="submitting"
              type="button"
              @click="chooseLevel(option.level)"
            >
              <span class="assess-option__mark" aria-hidden="true">
                {{ option.symbol }}
              </span>
              <span class="assess-option__body">
                <span class="assess-option__label">{{ option.label }}</span>
                <span class="assess-option__hint">{{ option.hint }}</span>
              </span>
              <span
                v-if="currentLevel === option.level"
                class="assess-option__check"
              >
                已记录
              </span>
            </button>
          </div>
          <p v-if="saveMessage" class="assess-card__notice" role="status">
            {{ saveMessage }}
          </p>
        </article>

        <div class="assess-nav">
          <BigButton
            :disabled="currentIndex <= 0 || submitting"
            tone="ghost"
            @click="goPrev"
          >
            上一项
          </BigButton>
          <span class="assess-nav__tip">
            {{
              isCurrentPendingSync
                ? '这一项先在本机里，联网后会自己同步'
                : '选好就会记下来，可以回上一项改一改'
            }}
          </span>
        </div>
      </section>
    </template>
  </main>
</template>

<style scoped>
.assess-page {
  width: min(960px, 100%);
}

.assess-topbar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-5);
}

.assess-topbar__info {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
}

.assess-topbar__title {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-500);
}

.assess-topbar__spacer {
  width: 1px;
  height: 1px;
}

.assess-notice {
  padding: var(--space-3) var(--space-4);
  margin: 0 0 var(--space-4);
  font-size: 15px;
  line-height: 1.5;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-md);
}

.assess-state,
.assess-done {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-12) var(--space-8);
  text-align: center;
}

.assess-state__icon,
.assess-done__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 104px;
  height: 104px;
  font-size: 54px;
  color: var(--aiep-purple-500);
  background: var(--aiep-purple-100);
  border-radius: 50%;
  box-shadow: var(--shadow-soft);
}

.assess-state__title,
.assess-done__title {
  margin: var(--space-2) 0 0;
  font-size: 32px;
  line-height: 1.3;
  color: var(--ink-700);
}

.assess-state__text,
.assess-done__text {
  max-width: 520px;
  margin: 0;
  font-size: 19px;
  line-height: 1.65;
  color: var(--ink-500);
}

.assess-state__actions,
.assess-done__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  justify-content: center;
  margin-top: var(--space-4);
}

.assess-done__eyebrow {
  margin: var(--space-4) 0 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--aiep-purple-700);
  letter-spacing: 0.04em;
}

.assess-done__progress {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  margin-top: var(--space-4);
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-500);
}

.assess-progress {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--space-4) var(--space-5);
  margin-bottom: var(--space-5);
}

.assess-progress__text {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-500);
}

.assess-card {
  box-sizing: border-box;
  padding: var(--space-8);
}

.assess-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  margin-bottom: var(--space-5);
}

.assess-card__task {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-500);
}

.assess-card__guide {
  margin: 0 0 var(--space-3);
  font-size: 36px;
  line-height: 1.45;
  color: var(--ink-700);
  letter-spacing: 0.01em;
}

.assess-card__hint {
  margin: 0 0 var(--space-5);
  font-size: 18px;
  line-height: 1.6;
  color: var(--ink-500);
}

.assess-card__saved {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 var(--space-4);
  margin: 0 0 var(--space-4);
  font-size: 17px;
  font-weight: 700;
  color: var(--sem-ok-ink);
  background: var(--state-ok-bg);
  border-radius: var(--radius-pill);
}

.assess-options {
  display: grid;
  gap: var(--space-4);
  margin-top: var(--space-2);
}

.assess-option {
  box-sizing: border-box;
  display: flex;
  gap: var(--space-4);
  align-items: center;
  width: 100%;
  min-height: 96px;
  padding: var(--space-5) var(--space-6);
  color: var(--ink-700);
  text-align: left;
  background: var(--sky-mist);
  border: 3px solid transparent;
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-1);
  transition:
    transform var(--dur-fast) var(--ease-bounce),
    border-color var(--dur-fast) var(--ease-soft),
    box-shadow var(--dur-fast) var(--ease-soft);
}

.assess-option:hover {
  box-shadow: var(--shadow-2);
  transform: translateY(-2px);
}

.assess-option:active {
  transform: scale(0.99);
}

.assess-option:disabled {
  cursor: wait;
  opacity: 0.7;
}

.assess-option--one {
  background: var(--block-mint);
}

.assess-option--two {
  background: var(--block-cream);
}

.assess-option--three {
  background: var(--block-lavender);
}

.assess-option--selected {
  border-color: var(--aiep-purple-700);
  box-shadow: var(--focus-ring);
}

.assess-option--pending {
  border-style: dashed;
}

.assess-option__mark {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  font-size: 26px;
  color: var(--aiep-purple-700);
  background: var(--cloud);
  border-radius: 50%;
  box-shadow: var(--shadow-1);
}

.assess-option__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.assess-option__label {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.3;
  color: var(--ink-700);
}

.assess-option__hint {
  font-size: 16px;
  color: var(--ink-500);
}

.assess-option__check {
  flex: 0 0 auto;
  padding: var(--space-1) var(--space-3);
  font-size: 14px;
  font-weight: 700;
  color: var(--bg-white);
  background: var(--aiep-purple-700);
  border-radius: var(--radius-pill);
}

.assess-card__notice {
  padding: var(--space-3) var(--space-4);
  margin: var(--space-4) 0 0;
  font-size: 15px;
  line-height: 1.5;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-md);
}

.assess-nav {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  margin-top: var(--space-5);
}

.assess-nav__tip {
  flex: 1;
  min-width: 200px;
  font-size: 15px;
  color: var(--ink-500);
  text-align: center;
}

@media (max-width: 720px) {
  .assess-card {
    padding: var(--space-6) var(--space-5);
  }

  .assess-card__guide {
    font-size: 28px;
  }

  .assess-option {
    min-height: 88px;
    padding: var(--space-4);
  }

  .assess-option__label {
    font-size: 21px;
  }

  .assess-option__mark {
    width: 48px;
    height: 48px;
  }

  .assess-state__title,
  .assess-done__title {
    font-size: 26px;
  }
}
</style>
