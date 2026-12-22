<script lang="ts" setup>
import type { OfflineTrainSession } from '#/utils/offlineQueue';
import type { ActiveTrainSession, TrainResultSummary } from '#/utils/train';

import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import {
  abortChildTrainSessionApi,
  finishChildTrainSessionApi,
} from '#/api/child';
import { ApiError } from '#/api/request';
import BigButton from '#/components/BigButton.vue';
import ProgressDots from '#/components/ProgressDots.vue';
import TrainStage from '#/components/TrainStage.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { speak, stopSpeaking } from '#/utils/speech';
import {
  activeTrainKey,
  formatLocalDateTime,
  readActiveTrainSession,
  removeKey,
  trainResultKey,
  writeJson,
} from '#/utils/train';

defineOptions({ name: 'TrainRunView' });

interface StageCard {
  id: number;
  symbol: string;
}

const SYMBOL_POOL = [
  '🌟',
  '🌈',
  '🍀',
  '🎈',
  '🐰',
  '🐻',
  '🦊',
  '🐳',
  '☀️',
  '🌸',
  '🍎',
  '⭐',
];

const ABORT_REASONS = ['儿童不适', '情绪有变化', '设备问题', '其他'];
const ENCOURAGEMENTS = [
  '找到啦，真棒！',
  '亮眼睛真厉害！',
  '就是它，太好了！',
  '你找到了，真专注！',
];

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const planItemId = computed(() => String(route.params.planItemId ?? ''));
const active = ref<ActiveTrainSession | null>(null);
const ready = ref(false);
const saving = ref(false);
const paused = ref(false);
const nowMs = ref(Date.now());

const cards = ref<StageCard[]>([]);
const targetSymbol = ref('');
const feedback = ref('');
const feedbackTone = ref<'gentle' | 'good' | 'idle'>('idle');
const highlightIndex = ref(-1);
const completedRounds = ref(0);
const hits = ref(0);
const wrong = ref(0);
const prompts = ref(0);
const reactionList = ref<number[]>([]);
const roundStates = ref<boolean[]>([]);
const saveError = ref('');

const showFinishModal = ref(false);
const showAbortModal = ref(false);
const abortChoice = ref('');
const abortOther = ref('');
const abortError = ref('');

let tickTimer: number | undefined;
let roundTimer: number | undefined;
let roundShownAt = 0;
let timeoutTriggered = false;
let cardSeed = 0;

function tenantId(): string {
  return auth.operator?.tenantId || auth.tenantId || '';
}

function userId(): string {
  return String(auth.operator?.userId ?? '');
}

const activeKey = computed(() =>
  activeTrainKey(tenantId(), userId(), planItemId.value),
);

const resultKey = computed(() =>
  trainResultKey(tenantId(), userId(), planItemId.value),
);

const totalRounds = computed(() => active.value?.totalRounds ?? 8);
const maxSeconds = computed(
  () => Math.max(1, active.value?.maxMinutes ?? 15) * 60,
);
const elapsedRaw = computed(() => {
  if (!active.value) return 0;
  return Math.max(
    0,
    Math.floor((nowMs.value - active.value.startedAtMs) / 1000),
  );
});
const remainingSec = computed(() =>
  Math.max(0, maxSeconds.value - elapsedRaw.value),
);
const remainingText = computed(() => {
  const safe = Math.max(0, remainingSec.value);
  const minutes = Math.floor(safe / 60);
  const seconds = safe % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
});
const offlineRunning = computed(
  () => Boolean(active.value?.offlineOrigin) || !offline.online,
);
const progressStates = computed(() =>
  Array.from(
    { length: totalRounds.value },
    (_, index) => index < completedRounds.value,
  ),
);
const progressIndex = computed(() =>
  Math.min(completedRounds.value, Math.max(0, totalRounds.value - 1)),
);
const abortFinalReason = computed(() =>
  abortChoice.value === '其他' ? abortOther.value.trim() : abortChoice.value,
);

function shuffle<T>(input: T[]): T[] {
  const result = [...input];
  for (let i = result.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1));
    [result[i], result[j]] = [result[j] as T, result[i] as T];
  }
  return result;
}

function buildRound(): void {
  const target =
    SYMBOL_POOL[Math.floor(Math.random() * SYMBOL_POOL.length)] ?? '🌟';
  targetSymbol.value = target;
  const others = shuffle(SYMBOL_POOL.filter((item) => item !== target)).slice(
    0,
    8,
  );
  const symbols = shuffle([target, ...others]);
  cardSeed += 1;
  cards.value = symbols.map((symbol, index) => ({
    id: cardSeed * 100 + index,
    symbol,
  }));
  highlightIndex.value = -1;
  feedback.value = '';
  feedbackTone.value = 'idle';
  roundShownAt = performance.now();
}

function buildMetrics(): Record<string, number> {
  const total = Math.max(1, totalRounds.value);
  const attempts = hits.value + wrong.value;
  const avgReaction =
    reactionList.value.length > 0
      ? Math.round(
          reactionList.value.reduce((sum, item) => sum + item, 0) /
            reactionList.value.length,
        )
      : 0;
  return {
    accuracy: Number((hits.value / Math.max(1, attempts)).toFixed(4)),
    avgReactionMs: Math.max(0, avgReaction),
    completion: Number((completedRounds.value / total).toFixed(4)),
    prompts: prompts.value,
    rounds: completedRounds.value,
  };
}

function onPick(index: number): void {
  if (!active.value || paused.value || saving.value) return;
  const card = cards.value[index];
  if (!card) return;
  const reactionMs = Math.max(0, Math.round(performance.now() - roundShownAt));
  if (card.symbol === targetSymbol.value) {
    hits.value += 1;
    completedRounds.value += 1;
    roundStates.value[completedRounds.value - 1] = true;
    reactionList.value = [...reactionList.value, reactionMs];
    feedback.value =
      ENCOURAGEMENTS[completedRounds.value % ENCOURAGEMENTS.length] ??
      '找到啦，真棒！';
    feedbackTone.value = 'good';
    highlightIndex.value = index;
    if (completedRounds.value >= totalRounds.value) {
      if (roundTimer !== undefined) window.clearTimeout(roundTimer);
      roundTimer = window.setTimeout(() => {
        void finishSession();
      }, 800);
      return;
    }
    if (roundTimer !== undefined) window.clearTimeout(roundTimer);
    roundTimer = window.setTimeout(() => {
      if (!saving.value && active.value) {
        buildRound();
      }
    }, 750);
    return;
  }
  wrong.value += 1;
  feedback.value = '再看看，慢慢来，老师陪着你';
  feedbackTone.value = 'gentle';
}

function usePrompt(): void {
  if (!active.value || paused.value || saving.value) return;
  const targetIndex = cards.value.findIndex(
    (card) => card.symbol === targetSymbol.value,
  );
  if (targetIndex === -1) return;
  prompts.value += 1;
  highlightIndex.value = targetIndex;
  feedback.value = '在这里，慢慢看，轻轻点一下';
  feedbackTone.value = 'gentle';
  speak('在这里，慢慢来');
}

function resolveDuration(): number {
  if (!active.value) return 1;
  const raw = Math.floor((Date.now() - active.value.startedAtMs) / 1000);
  return Math.max(1, Math.min(maxSeconds.value, raw));
}

function buildQueuedPayload(
  status: '1' | '2',
  endTime: string,
  metrics?: Record<string, number>,
  abortReason?: string,
): OfflineTrainSession {
  const session = active.value;
  if (!session) {
    throw new Error('训练场次不存在');
  }
  return {
    abortReason,
    childId: session.childId,
    childName: session.childName,
    dataSource: '1',
    deviceId: session.deviceId,
    endTime,
    goalId: session.goalId,
    levelId: session.levelId,
    metrics,
    offlineFlag: '1',
    origin: session.serverStarted ? 'online' : 'offline',
    planItemId: session.planItemId,
    sessionId: session.sessionId,
    source: '1',
    startTime: session.startedAt,
    status,
    title: session.title,
  };
}

function ensureFullscreenExit(): void {
  try {
    if (document.fullscreenElement && document.exitFullscreen) {
      void document.exitFullscreen();
    }
  } catch {
    // ignore
  }
}

function writeResultAndGo(
  status: '1' | '2',
  durationSec: number,
  metrics: Record<string, number>,
  queued: boolean,
  abortReason?: string,
): void {
  const session = active.value;
  if (!session) return;
  const summary: TrainResultSummary = {
    abortReason,
    accuracy: Number(metrics.accuracy ?? 0),
    childName: session.childName,
    completion: Number(metrics.completion ?? 0),
    durationSec,
    offlineOrigin: session.offlineOrigin,
    planItemId: session.planItemId,
    prompts: Number(metrics.prompts ?? 0),
    queued,
    rounds: Number(metrics.rounds ?? completedRounds.value),
    sessionId: session.sessionId,
    status,
    title: session.title,
    totalRounds: totalRounds.value,
  };
  writeJson(resultKey.value, summary);
  removeKey(activeKey.value);
  active.value = null;
  stopSpeaking();
  ensureFullscreenExit();
  void router.replace({
    name: 'train-done',
    params: { planItemId: planItemId.value },
  });
}

async function finishSession(): Promise<void> {
  const session = active.value;
  if (!session || saving.value) return;
  saving.value = true;
  saveError.value = '';
  showFinishModal.value = false;
  if (roundTimer !== undefined) window.clearTimeout(roundTimer);
  stopSpeaking();
  const duration = resolveDuration();
  const endTime = formatLocalDateTime(
    new Date(session.startedAtMs + duration * 1000),
  );
  const metrics = buildMetrics();
  let queued = false;
  let finalDuration = duration;

  if (session.serverStarted && offline.online) {
    try {
      const saved = await finishChildTrainSessionApi(session.sessionId, {
        endTime,
        metrics,
      });
      offline.setOnline(true);
      finalDuration = saved.durationSec ?? duration;
    } catch (error) {
      if (error instanceof ApiError && error.code === 40_904) {
        // 服务端已完成（可能上次响应丢失），按已保存处理
      } else if (
        error instanceof ApiError &&
        (error.isNetwork || error.code === 0)
      ) {
        offline.setOnline(false);
        await offline.enqueueTrainSession(
          buildQueuedPayload('1', endTime, metrics),
        );
        queued = true;
      } else if (error instanceof ApiError) {
        if (error.code !== 401) {
          saveError.value =
            error.code === 40_301
              ? '需要老师重新确认同意书，暂时不能保存完成记录'
              : error.message || '保存还没有成功，请叫老师来看看';
        }
        saving.value = false;
        return;
      } else {
        saveError.value = '保存还没有成功，请叫老师来看看';
        saving.value = false;
        return;
      }
    }
  } else {
    await offline.enqueueTrainSession(
      buildQueuedPayload('1', endTime, metrics),
    );
    queued = true;
  }
  writeResultAndGo('1', finalDuration, metrics, queued);
}

function openAbortModal(): void {
  if (saving.value) return;
  paused.value = true;
  abortChoice.value = '';
  abortOther.value = '';
  abortError.value = '';
  showAbortModal.value = true;
  stopSpeaking();
}

function closeAbortModal(): void {
  showAbortModal.value = false;
  abortError.value = '';
}

function confirmAbort(): void {
  const reason = abortFinalReason.value;
  if (!reason) {
    abortError.value = '请选一个原因，老师好记录一下';
    return;
  }
  if (reason.length > 200) {
    abortError.value = '原因写得有点长，请缩短一些';
    return;
  }
  void abortSession(reason);
}

async function abortSession(reason: string): Promise<void> {
  const session = active.value;
  if (!session || saving.value) return;
  saving.value = true;
  saveError.value = '';
  if (roundTimer !== undefined) window.clearTimeout(roundTimer);
  showAbortModal.value = false;
  stopSpeaking();
  const duration = resolveDuration();
  const endTime = formatLocalDateTime(
    new Date(session.startedAtMs + duration * 1000),
  );
  const metrics = buildMetrics();
  let queued = false;
  let finalDuration = duration;

  if (session.serverStarted && offline.online) {
    try {
      const saved = await abortChildTrainSessionApi(session.sessionId, {
        endTime,
        reason,
      });
      offline.setOnline(true);
      finalDuration = saved.durationSec ?? duration;
    } catch (error) {
      if (error instanceof ApiError && error.code === 40_904) {
        // 服务端已结束，按已保存处理
      } else if (
        error instanceof ApiError &&
        (error.isNetwork || error.code === 0)
      ) {
        offline.setOnline(false);
        await offline.enqueueTrainSession(
          buildQueuedPayload('2', endTime, metrics, reason),
        );
        queued = true;
      } else if (error instanceof ApiError) {
        if (error.code !== 401) {
          saveError.value = error.message || '暂时没有保存好，请再试一次';
        }
        saving.value = false;
        return;
      } else {
        saveError.value = '暂时没有保存好，请再试一次';
        saving.value = false;
        return;
      }
    }
  } else {
    await offline.enqueueTrainSession(
      buildQueuedPayload('2', endTime, metrics, reason),
    );
    queued = true;
  }
  writeResultAndGo('2', finalDuration, metrics, queued, reason);
}

function confirmFinish(): void {
  void finishSession();
}

function tick(): void {
  nowMs.value = Date.now();
  if (
    active.value &&
    !saving.value &&
    !timeoutTriggered &&
    remainingSec.value <= 0
  ) {
    timeoutTriggered = true;
    void finishSession();
  }
}

function onVisibilityChange(): void {
  if (!document.hidden) tick();
}

onMounted(() => {
  const session = readActiveTrainSession(activeKey.value);
  if (!session || String(session.planItemId) !== planItemId.value) {
    void router.replace({
      name: 'train-prepare',
      params: { planItemId: planItemId.value },
    });
    return;
  }
  active.value = session;
  nowMs.value = Date.now();
  buildRound();
  ready.value = true;
  tickTimer = window.setInterval(tick, 500);
  document.addEventListener('visibilitychange', onVisibilityChange);
  try {
    if (
      document.documentElement.requestFullscreen &&
      !document.fullscreenElement
    ) {
      void document.documentElement.requestFullscreen().catch(() => {});
    }
  } catch {
    // ignore
  }
  if (session.playDesc) {
    speak(session.playDesc);
  }
});

onBeforeUnmount(() => {
  if (tickTimer !== undefined) window.clearInterval(tickTimer);
  if (roundTimer !== undefined) window.clearTimeout(roundTimer);
  document.removeEventListener('visibilitychange', onVisibilityChange);
  stopSpeaking();
  ensureFullscreenExit();
});
</script>

<template>
  <main class="run-page">
    <div v-if="!ready || !active" class="run-loading">正在进入训练…</div>
    <template v-else>
      <header class="run-top glass-panel">
        <div class="run-top__intro">
          <span class="child-pill child-pill--lavender">
            {{ active.childName }}
          </span>
          <div>
            <p class="run-top__eyebrow">今天的训练 · {{ active.levelName }}</p>
            <p class="run-top__title">
              第 {{ Math.min(completedRounds + 1, totalRounds) }} /
              {{ totalRounds }} 轮
            </p>
          </div>
        </div>

        <ProgressDots
          :current="progressIndex"
          :record-states="progressStates"
          :total="totalRounds"
        />

        <div class="run-top__status">
          <span
            :class="{ 'run-top__timer--offline': offlineRunning }"
            class="run-top__timer"
          >
            还可以练 {{ remainingText }}
          </span>
          <span v-if="offlineRunning" class="child-pill child-pill--peach">
            离线进行中
          </span>
        </div>
      </header>

      <p v-if="saveError" class="run-error" role="alert">{{ saveError }}</p>

      <section class="run-main">
        <TrainStage
          :cards="cards"
          :disabled="paused || saving"
          :feedback="feedback"
          :feedback-tone="feedbackTone"
          :highlight-index="highlightIndex"
          :target-symbol="targetSymbol"
          @pick="onPick"
        />

        <div class="run-actions">
          <BigButton tone="soft" @click="usePrompt">老师提示</BigButton>
          <BigButton
            :disabled="saving"
            tone="ghost"
            @click="
              paused = true;
              showFinishModal = true;
            "
          >
            完成训练
          </BigButton>
          <BigButton :disabled="saving" tone="ghost" @click="paused = !paused">
            {{ paused ? '继续训练' : '暂停一下' }}
          </BigButton>
          <BigButton :disabled="saving" tone="soft" @click="openAbortModal">
            休息一下
          </BigButton>
        </div>
      </section>

      <div v-if="paused && !showAbortModal" class="run-mask">
        <section class="run-modal glass-panel">
          <span class="child-pill child-pill--mint">休息一下</span>
          <h2 class="run-modal__title">准备好了再继续</h2>
          <p class="run-modal__text">
            可以先喝口水、动动小手，老师会在这里等你。
          </p>
          <div class="run-modal__actions">
            <BigButton @click="paused = false">继续训练</BigButton>
          </div>
        </section>
      </div>

      <div v-if="showFinishModal" class="run-mask">
        <section class="run-modal glass-panel">
          <span class="child-pill child-pill--lavender">完成训练</span>
          <h2 class="run-modal__title">现在就完成吗？</h2>
          <p class="run-modal__text">
            已经做过的每一轮都算数，老师会帮你记下来。
          </p>
          <div class="run-modal__actions">
            <BigButton
              tone="ghost"
              @click="
                showFinishModal = false;
                paused = false;
              "
            >
              继续练
            </BigButton>
            <BigButton :disabled="saving" @click="confirmFinish">
              {{ saving ? '正在保存…' : '完成并保存' }}
            </BigButton>
          </div>
        </section>
      </div>

      <div v-if="showAbortModal" class="run-mask">
        <section class="run-modal glass-panel">
          <span class="child-pill child-pill--peach">休息一下</span>
          <h2 class="run-modal__title">先练到这里也可以</h2>
          <p class="run-modal__text">
            请老师选一个原因，已经练习的时间会好好记录下来。
          </p>
          <div class="run-reasons" role="group" aria-label="中止原因">
            <button
              v-for="reason in ABORT_REASONS"
              :key="reason"
              :class="{ 'run-reason--active': abortChoice === reason }"
              class="run-reason"
              type="button"
              @click="abortChoice = reason"
            >
              {{ reason }}
            </button>
          </div>
          <label v-if="abortChoice === '其他'" class="run-other">
            <span>请简单写一写原因</span>
            <input
              v-model="abortOther"
              maxlength="60"
              placeholder="比如：想先喝口水"
              type="text"
            />
          </label>
          <p v-if="abortError" class="run-reason-error" role="alert">
            {{ abortError }}
          </p>
          <div class="run-modal__actions">
            <BigButton
              tone="ghost"
              @click="
                closeAbortModal();
                paused = false;
              "
            >
              再练一会儿
            </BigButton>
            <BigButton :disabled="saving" @click="confirmAbort">
              {{ saving ? '正在保存…' : '结束训练' }}
            </BigButton>
          </div>
        </section>
      </div>
    </template>
  </main>
</template>

<style scoped>
.run-page {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  width: min(1080px, 100%);
  min-height: 100vh;
  padding: var(--space-5) var(--space-5) var(--space-8);
  margin: 0 auto;
}

.run-loading {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: var(--ink-500);
}

.run-top {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--space-4) var(--space-5);
}

.run-top__intro {
  display: flex;
  gap: var(--space-3);
  align-items: center;
}

.run-top__eyebrow {
  margin: 0 0 var(--space-1);
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-500);
}

.run-top__title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-700);
}

.run-top__status {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
}

.run-top__timer {
  display: inline-flex;
  align-items: center;
  min-height: var(--tap-child);
  padding: 0 var(--space-4);
  font-size: 18px;
  font-weight: 700;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-pill);
}

.run-top__timer--offline {
  color: var(--state-warn);
  background: var(--state-warn-bg);
}

.run-error {
  padding: var(--space-3) var(--space-4);
  margin: 0;
  font-size: 16px;
  color: var(--state-warn);
  background: var(--state-warn-bg);
  border-radius: var(--radius-md);
}

.run-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-6);
  align-items: center;
  justify-content: center;
}

.run-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
}

.run-mask {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-5);
  background: var(--state-muted);
  opacity: 0.98;
}

.run-modal {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  width: min(600px, 100%);
  padding: var(--space-8);
  text-align: center;
}

.run-modal__title {
  margin: var(--space-2) 0 0;
  font-size: 30px;
  line-height: 1.25;
  color: var(--ink-700);
}

.run-modal__text {
  margin: 0;
  font-size: 18px;
  line-height: 1.6;
  color: var(--ink-500);
}

.run-modal__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  justify-content: center;
  margin-top: var(--space-3);
}

.run-reasons {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  width: 100%;
  margin-top: var(--space-2);
}

.run-reason {
  min-height: var(--tap-child-lg);
  padding: var(--space-3) var(--space-4);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-700);
  background: var(--sky-mist);
  border: 2px solid transparent;
  border-radius: var(--radius-lg);
}

.run-reason--active {
  color: var(--aiep-purple-700);
  background: var(--aiep-purple-100);
  border-color: var(--aiep-purple-400);
}

.run-other {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  width: 100%;
  font-size: 15px;
  color: var(--ink-500);
  text-align: left;
}

.run-other input {
  min-height: var(--tap-child);
  padding: 0 var(--space-4);
  font-size: 17px;
  color: var(--ink-700);
  background: var(--sky-mist);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-md);
}

.run-reason-error {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--state-warn);
}

@media (max-width: 720px) {
  .run-page {
    padding: var(--space-3) var(--space-3) var(--space-6);
  }

  .run-top {
    justify-content: center;
    text-align: center;
  }

  .run-reasons {
    grid-template-columns: 1fr;
  }

  .run-modal {
    padding: var(--space-5);
  }
}
</style>
