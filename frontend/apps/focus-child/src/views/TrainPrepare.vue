<script lang="ts" setup>
import type { ChildTrainDetail } from '#/api/child';
import type { ActiveTrainSession } from '#/utils/train';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { getChildTrainDetailApi, startChildTrainSessionApi } from '#/api/child';
import { ApiError } from '#/api/request';
import BigButton from '#/components/BigButton.vue';
import OfflineBanner from '#/components/OfflineBanner.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { getDeviceId } from '#/utils/deviceId';
import { createSessionId } from '#/utils/offlineQueue';
import { speak, stopSpeaking } from '#/utils/speech';
import {
  activeTrainKey,
  formatLocalDateTime,
  readActiveTrainSession,
  readCachedTrainDetail,
  totalRoundsForDifficulty,
  trainDetailCacheKey,
  writeJson,
} from '#/utils/train';

defineOptions({ name: 'TrainPrepareView' });

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const planItemId = computed(() => String(route.params.planItemId ?? ''));
const detail = ref<ChildTrainDetail | null>(null);
const loading = ref(true);
const starting = ref(false);
const errorMessage = ref('');
const offlineNotice = ref('');
const activeSession = ref<ActiveTrainSession | null>(null);

function tenantId(): string {
  return auth.operator?.tenantId || auth.tenantId || '';
}

function userId(): string {
  return String(auth.operator?.userId ?? '');
}

const cacheKey = computed(() =>
  trainDetailCacheKey(tenantId(), userId(), planItemId.value),
);

const activeKey = computed(() =>
  activeTrainKey(tenantId(), userId(), planItemId.value),
);

const difficultyText = computed(() => {
  const value = detail.value?.difficulty;
  if (value === '1') return '难度 1 · 轻松起步';
  if (value === '3') return '难度 3 · 小挑战';
  return '难度 2 · 刚刚好';
});

const goalText = computed(
  () => detail.value?.goalDesc || '跟着老师的节奏，完成今天的小关卡',
);

function describeError(error: ApiError): string {
  switch (error.code) {
    case 404: {
      return '这项训练暂时找不到了，请回到任务列表看一看';
    }
    case 40_301: {
      return '这项训练需要老师先确认同意书，请找老师帮帮忙';
    }
    case 40_303: {
      return '这项训练不在当前老师的陪伴名单里，请换回自己的账号';
    }
    case 40_904: {
      return '这项训练现在不能开始啦，请回到任务列表看看其他小任务';
    }
    default: {
      return error.message;
    }
  }
}

async function loadDetail(): Promise<void> {
  loading.value = true;
  errorMessage.value = '';
  offlineNotice.value = '';
  offline.loadQueue();
  if (offline.online && offline.pendingCount > 0) {
    await offline.syncPending();
  }
  activeSession.value = readActiveTrainSession(activeKey.value);
  try {
    const data = await getChildTrainDetailApi(planItemId.value);
    detail.value = data;
    writeJson(cacheKey.value, data);
    offline.setOnline(true);
  } catch (error) {
    if (error instanceof ApiError && error.isNetwork) {
      offline.setOnline(false);
      const cached = readCachedTrainDetail(cacheKey.value);
      if (cached) {
        detail.value = cached;
        offlineNotice.value =
          '现在没有网络，先显示上次的准备内容，可以离线开始训练';
      } else {
        detail.value = null;
        errorMessage.value = '现在没有网络，联网后再看看这项训练';
      }
    } else if (error instanceof ApiError) {
      if (error.code !== 401) {
        errorMessage.value = describeError(error);
      }
    } else {
      errorMessage.value = '训练还没有准备好，请稍后再试一次';
    }
  } finally {
    loading.value = false;
  }
}

function listenGuide(): void {
  if (detail.value?.playDesc) {
    speak(detail.value.playDesc);
  }
}

async function enterFullscreen(): Promise<void> {
  try {
    if (document.documentElement.requestFullscreen) {
      await document.documentElement.requestFullscreen();
    }
  } catch {
    // 浏览器不支持或用户拒绝全屏时保持页面内全屏布局
  }
}

function continueRun(): void {
  if (!activeSession.value) return;
  void router.push({
    name: 'train-run',
    params: { planItemId: planItemId.value },
  });
}

async function startTrain(): Promise<void> {
  if (starting.value) return;
  if (activeSession.value) {
    continueRun();
    return;
  }
  const data = detail.value;
  if (!data) {
    errorMessage.value = '训练内容还没有加载出来，请稍后再试一次';
    return;
  }
  starting.value = true;
  errorMessage.value = '';
  stopSpeaking();
  const sessionId = createSessionId();
  const deviceId = getDeviceId();
  const now = new Date();
  let offlineOrigin =
    !offline.online ||
    (typeof navigator !== 'undefined' && navigator.onLine === false);
  if (!offlineOrigin) {
    try {
      await startChildTrainSessionApi({
        childId: data.childId,
        deviceId,
        planItemId: data.planItemId,
        sessionId,
        source: '1',
      });
      offline.setOnline(true);
    } catch (error) {
      if (error instanceof ApiError && error.isNetwork) {
        offline.setOnline(false);
        offlineOrigin = true;
      } else if (error instanceof ApiError) {
        if (error.code !== 401) {
          errorMessage.value = describeError(error);
        }
        starting.value = false;
        return;
      } else {
        errorMessage.value = '开始训练还没有成功，请再试一次';
        starting.value = false;
        return;
      }
    }
  }
  const detailSnapshot: ActiveTrainSession = {
    activityDesc: data.activityDesc ?? undefined,
    childId: data.childId,
    childName: data.childName,
    deviceId,
    difficulty: data.difficulty,
    gameType: data.gameType,
    goalDesc: data.goalDesc ?? undefined,
    goalId: data.goalId,
    levelCode: data.levelCode,
    levelId: data.levelId,
    levelName: data.levelName,
    maxMinutes: Math.max(1, data.maxMinutes || data.minutes || 15),
    minutes: data.minutes,
    offlineOrigin,
    planItemId: data.planItemId,
    playDesc: data.playDesc,
    serverStarted: !offlineOrigin,
    subjectName: data.subjectName ?? undefined,
    toolName: data.toolName ?? undefined,
    sessionId,
    startedAt: formatLocalDateTime(now),
    startedAtMs: now.getTime(),
    title: data.levelName,
    totalRounds: totalRoundsForDifficulty(data.difficulty),
  };
  writeJson(activeKey.value, detailSnapshot);
  activeSession.value = detailSnapshot;
  starting.value = false;
  await enterFullscreen();
  await router.push({
    name: 'train-run',
    params: { planItemId: planItemId.value },
  });
}

onMounted(() => {
  void loadDetail();
});
</script>

<template>
  <main class="prepare-page child-page">
    <header class="prepare-head">
      <RouterLink class="child-icon-button" to="/"> ← 回到任务 </RouterLink>
      <h1 class="prepare-title">训练准备</h1>
      <span class="prepare-head__spacer"></span>
    </header>

    <OfflineBanner
      :online="offline.online"
      :pending-count="offline.pendingCount"
    />

    <div v-if="loading" class="prepare-state glass-panel">
      <span class="prepare-state__dot" aria-hidden="true"></span>
      正在准备今天的小训练…
    </div>

    <section v-else-if="!detail" class="prepare-empty glass-panel">
      <div class="prepare-empty__mark" aria-hidden="true">☁</div>
      <h2 class="prepare-empty__title">训练还没有准备好</h2>
      <p class="prepare-empty__text">
        {{ errorMessage || '先回到任务列表看一看吧。' }}
      </p>
      <div class="prepare-actions">
        <RouterLink class="child-icon-button" to="/">回到任务</RouterLink>
        <BigButton tone="soft" @click="loadDetail">再看一看</BigButton>
      </div>
    </section>

    <template v-else>
      <p v-if="offlineNotice" class="prepare-notice" role="status">
        {{ offlineNotice }}
      </p>
      <p v-if="errorMessage" class="prepare-notice" role="alert">
        {{ errorMessage }}
      </p>

      <section class="prepare-hero glass-panel">
        <div class="prepare-hero__top">
          <span class="child-pill child-pill--lavender">
            {{ detail.childName }}
          </span>
          <span class="child-pill child-pill--mint">
            约 {{ detail.minutes || detail.maxMinutes }} 分钟
          </span>
          <span v-if="detail.toolName" class="child-pill child-pill--peach">
            {{ detail.toolName }}
          </span>
        </div>
        <p class="prepare-hero__eyebrow">
          {{ detail.planNo }} · 第 {{ detail.planVersion }} 版 · 今天的小训练
        </p>
        <h2 class="prepare-hero__title">{{ detail.levelName }}</h2>
        <p class="prepare-hero__sub">
          {{ detail.levelCode }} · {{ difficultyText }}
          <template v-if="detail.subjectName">
            · {{ detail.subjectName }}科目
          </template>
        </p>
        <div class="prepare-hero__adult" role="note">
          <span class="prepare-hero__adult-icon" aria-hidden="true">🤝</span>
          <div>
            <p class="prepare-hero__adult-title">需要成人陪同</p>
            <p class="prepare-hero__adult-text">
              {{ detail.adultCompanionNotice }}
            </p>
          </div>
        </div>
      </section>

      <div class="prepare-grid">
        <article class="prepare-card glass-panel">
          <span class="child-pill child-pill--peach">今天的小目标</span>
          <h3 class="prepare-card__title">{{ goalText }}</h3>
          <p v-if="detail.activityDesc" class="prepare-card__text">
            {{ detail.activityDesc }}
          </p>
          <p v-if="detail.goalDesc" class="prepare-card__hint">
            完成小关卡的同时，也在练习这个小目标。
          </p>
        </article>

        <article class="prepare-card glass-panel">
          <span class="child-pill child-pill--lavender">怎么玩</span>
          <h3 class="prepare-card__title">{{ detail.levelName }}</h3>
          <p class="prepare-card__text">{{ detail.playDesc }}</p>
          <dl class="prepare-meta">
            <div>
              <dt>练习维度</dt>
              <dd>{{ detail.levelDimensions || '综合注意力' }}</dd>
            </div>
            <div>
              <dt>单次上限</dt>
              <dd>{{ detail.maxMinutes }} 分钟</dd>
            </div>
            <div>
              <dt>素材版本</dt>
              <dd>{{ detail.assetVersion }}</dd>
            </div>
          </dl>
          <BigButton tone="ghost" @click="listenGuide">听一听玩法</BigButton>
        </article>
      </div>

      <section v-if="activeSession" class="prepare-resume glass-panel">
        <div>
          <p class="prepare-resume__eyebrow">上次的训练还在进行中</p>
          <p class="prepare-resume__text">
            {{ activeSession.childName }} ·
            {{ activeSession.title }}，可以接着继续。
          </p>
        </div>
        <span class="child-pill child-pill--mint">可以继续</span>
      </section>

      <div class="prepare-actions prepare-actions--main">
        <RouterLink class="child-icon-button" to="/">先休息一下</RouterLink>
        <BigButton :disabled="starting" @click="startTrain">
          {{ starting ? '正在准备…' : activeSession ? '继续训练' : '开始训练' }}
        </BigButton>
      </div>

      <p class="prepare-foot">慢慢来，不着急；老师会一直陪在你旁边。</p>
    </template>
  </main>
</template>

<style scoped>
.prepare-page {
  width: min(960px, 100%);
}

.prepare-head {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.prepare-title {
  margin: 0;
  font-size: 30px;
  color: var(--ink-700);
}

.prepare-head__spacer {
  width: var(--tap-child-lg);
}

.prepare-state,
.prepare-empty {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
  padding: var(--space-10) var(--space-6);
  text-align: center;
}

.prepare-state {
  flex-direction: row;
  font-size: 18px;
  color: var(--ink-500);
}

.prepare-state__dot {
  width: 12px;
  height: 12px;
  background: var(--aiep-purple-400);
  border-radius: 50%;
  animation: prepare-pulse 1s var(--ease-soft) infinite alternate;
}

.prepare-empty__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 84px;
  height: 84px;
  font-size: 42px;
  color: var(--aiep-purple-500);
  background: var(--aiep-purple-100);
  border-radius: 50%;
}

.prepare-empty__title {
  margin: 0;
  font-size: 26px;
  color: var(--ink-700);
}

.prepare-empty__text {
  max-width: 460px;
  margin: 0;
  font-size: 17px;
  line-height: 1.6;
  color: var(--ink-500);
}

.prepare-notice {
  padding: var(--space-3) var(--space-4);
  margin: 0 0 var(--space-4);
  font-size: 15px;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-md);
}

.prepare-hero {
  padding: var(--space-8);
  margin-bottom: var(--space-5);
}

.prepare-hero__top {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}

.prepare-hero__eyebrow {
  margin: 0 0 var(--space-2);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-500);
}

.prepare-hero__title {
  margin: 0 0 var(--space-2);
  font-size: 36px;
  line-height: 1.2;
  color: var(--ink-700);
}

.prepare-hero__sub {
  margin: 0 0 var(--space-5);
  font-size: 16px;
  color: var(--ink-500);
}

.prepare-hero__adult {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-4);
  background: var(--state-warn-bg);
  border-radius: var(--radius-lg);
}

.prepare-hero__adult-icon {
  font-size: 32px;
  line-height: 1;
}

.prepare-hero__adult-title {
  margin: 0 0 var(--space-1);
  font-size: 17px;
  font-weight: 700;
  color: var(--state-warn);
}

.prepare-hero__adult-text {
  margin: 0;
  font-size: 16px;
  line-height: 1.5;
  color: var(--state-warn);
}

.prepare-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}

.prepare-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: flex-start;
  padding: var(--space-6);
}

.prepare-card__title {
  margin: 0;
  font-size: 24px;
  line-height: 1.35;
  color: var(--ink-700);
}

.prepare-card__text {
  margin: 0;
  font-size: 17px;
  line-height: 1.65;
  color: var(--ink-600);
}

.prepare-card__hint {
  margin: 0;
  font-size: 14px;
  color: var(--ink-500);
}

.prepare-meta {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
  width: 100%;
  margin: var(--space-2) 0;
}

.prepare-meta div {
  padding: var(--space-3);
  background: var(--sky-mist);
  border-radius: var(--radius-md);
}

.prepare-meta dt {
  margin-bottom: var(--space-1);
  font-size: 13px;
  color: var(--ink-500);
}

.prepare-meta dd {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-700);
}

.prepare-resume {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--space-5) var(--space-6);
  margin-top: var(--space-5);
}

.prepare-resume__eyebrow {
  margin: 0 0 var(--space-1);
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-500);
}

.prepare-resume__text {
  margin: 0;
  font-size: 17px;
  color: var(--ink-700);
}

.prepare-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: center;
}

.prepare-actions--main {
  margin-top: var(--space-6);
}

.prepare-foot {
  margin: var(--space-6) 0 0;
  font-size: 15px;
  color: var(--ink-500);
  text-align: center;
}

@keyframes prepare-pulse {
  from {
    opacity: 0.35;
    transform: scale(0.8);
  }

  to {
    opacity: 1;
    transform: scale(1.2);
  }
}

@media (max-width: 760px) {
  .prepare-grid {
    grid-template-columns: 1fr;
  }

  .prepare-hero__title {
    font-size: 28px;
  }

  .prepare-meta {
    grid-template-columns: 1fr;
  }
}
</style>
