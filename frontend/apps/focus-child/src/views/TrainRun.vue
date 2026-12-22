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
  word?: string;
}

interface MemoryCell {
  id: number;
  picked: boolean;
  symbol: string;
  target: boolean;
}

interface SchultCell {
  done: boolean;
  id: number;
  value: number;
}

interface SoundItem {
  symbol: string;
  word: string;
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
  '🐼',
  '🦋',
  '🍓',
  '🚀',
];

const SOUND_ITEMS: SoundItem[] = [
  { symbol: '🍎', word: '苹果' },
  { symbol: '🍌', word: '香蕉' },
  { symbol: '🐶', word: '小狗' },
  { symbol: '🐱', word: '小猫' },
  { symbol: '🐰', word: '小兔' },
  { symbol: '🐟', word: '小鱼' },
  { symbol: '🐦', word: '小鸟' },
  { symbol: '☀️', word: '太阳' },
  { symbol: '⭐', word: '星星' },
  { symbol: '🌸', word: '花朵' },
  { symbol: '🚗', word: '汽车' },
  { symbol: '🎈', word: '气球' },
];

const TOOL_LABELS: Record<string, string> = {
  find_symbol: '找一找',
  go_nogo: '节奏红绿灯',
  memory_grid: '记忆方格',
  schulte_grid: '舒尔特方格',
  sound_match: '听音辨图',
};

const ABORT_REASONS = ['儿童不适', '情绪有变化', '设备问题', '其他'];
const ENCOURAGEMENTS = [
  '找到啦，真棒！',
  '亮眼睛真厉害！',
  '就是它，太好了！',
  '你找到了，真专注！',
];
const MEMORY_PRAISE = ['都记住啦，真棒！', '一个都没忘，太厉害了！', '记忆力真好！'];
const SCHULTE_PRAISE = ['全部按顺序点完啦！', '又快又准，真棒！', '数字小达人！'];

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
const targetWord = ref('');
const soundHint = ref('');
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

const memoryCells = ref<MemoryCell[]>([]);
const memoryPhase = ref<'answer' | 'show'>('show');
let memoryAnswerStart = 0;

const schulteCells = ref<SchultCell[]>([]);
const schulteNext = ref(1);
const schulteSize = ref(9);
let schulteStartedAt = 0;
const schulteTotal = computed(() => schulteSize.value);

const nogoPhase = ref<'green' | 'red' | 'wait'>('wait');
let pendingSignal: 'green' | 'red' = 'green';
let nogoSignalAt = 0;

const showFinishModal = ref(false);
const showAbortModal = ref(false);
const abortChoice = ref('');
const abortOther = ref('');
const abortError = ref('');

let tickTimer: number | undefined;
let roundTimer: number | undefined;
let speakTimer: number | undefined;
let roundShownAt = 0;
let timeoutTriggered = false;
let cardSeed = 0;
let roundResolved = false;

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

const gameType = computed(() => {
  const raw = active.value?.gameType || 'find_symbol';
  return TOOL_LABELS[raw] ? raw : 'find_symbol';
});
const toolLabel = computed(
  () =>
    active.value?.toolName ||
    TOOL_LABELS[gameType.value] ||
    '找一找',
);
const defaultHint = computed(() => {
  switch (gameType.value) {
    case 'memory_grid': {
      return memoryPhase.value === 'show'
        ? '仔细看，记住亮起来的小卡片'
        : '点出刚才亮起来的小卡片';
    }
    case 'schulte_grid': {
      return `从 1 开始，按顺序点数字，下一个是 ${schulteNext.value}`;
    }
    case 'sound_match': {
      return '听一听，找出听到的东西';
    }
    case 'go_nogo': {
      return nogoPhase.value === 'wait'
        ? '等一等，看信号'
        : nogoPhase.value === 'green'
          ? '绿灯！轻轻点一下'
          : '红灯！停一停，先不点';
    }
    default: {
      return '慢慢看，找到一样的就点它';
    }
  }
});

const memoryTargetsLeft = computed(
  () =>
    memoryCells.value.filter((cell) => cell.target && !cell.picked).length,
);
const schulteColumns = computed(() =>
  schulteSize.value <= 4 ? 2 : 3,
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

function clearRoundTimer(): void {
  if (roundTimer !== undefined) {
    window.clearTimeout(roundTimer);
    roundTimer = undefined;
  }
}

function scheduleRound(ms: number, fn: () => void): void {
  clearRoundTimer();
  roundTimer = window.setTimeout(fn, ms);
}

function clearSpeakTimer(): void {
  if (speakTimer !== undefined) {
    window.clearTimeout(speakTimer);
    speakTimer = undefined;
  }
}

function scheduleSpeak(ms: number, text: string): void {
  clearSpeakTimer();
  speakTimer = window.setTimeout(() => {
    if (active.value && !paused.value) {
      speak(text);
    }
  }, ms);
}

function difficultyLevel(): number {
  const d = active.value?.difficulty;
  if (d === '3') return 3;
  if (d === '2') return 2;
  return 1;
}

function startMemoryAnswer(): void {
  if (!active.value || gameType.value !== 'memory_grid') return;
  memoryPhase.value = 'answer';
  memoryAnswerStart = performance.now();
  highlightIndex.value = -1;
  feedback.value = '现在轮到你了，点出刚才亮起来的卡片';
  feedbackTone.value = 'gentle';
}

function buildMemoryRound(): void {
  const level = difficultyLevel();
  const targetCount = level === 1 ? 3 : level === 2 ? 4 : 5;
  const targetIndexes = new Set(
    shuffle([0, 1, 2, 3, 4, 5, 6, 7, 8]).slice(0, targetCount),
  );
  const symbols = shuffle(SYMBOL_POOL).slice(0, 9);
  memoryPhase.value = 'show';
  memoryCells.value = Array.from({ length: 9 }, (_, index) => ({
    id: cardSeed * 100 + index,
    picked: false,
    symbol: symbols[index] ?? '🌟',
    target: targetIndexes.has(index),
  }));
  feedback.value = '仔细看，记住亮起来的小卡片';
  feedbackTone.value = 'idle';
  speak(`记住 ${targetCount} 张亮起来的小卡片`);
  scheduleRound(2400, startMemoryAnswer);
}

function buildSchulteRound(): void {
  const level = difficultyLevel();
  const size = level === 1 ? 4 : 9;
  schulteSize.value = size;
  const values = shuffle(
    Array.from({ length: size }, (_, index) => index + 1),
  );
  schulteCells.value = values.map((value, index) => ({
    done: false,
    id: cardSeed * 100 + index,
    value,
  }));
  schulteNext.value = 1;
  schulteStartedAt = performance.now();
  highlightIndex.value = -1;
  feedback.value = '从数字 1 开始，按顺序轻轻点';
  feedbackTone.value = 'idle';
  speak('从数字 1 开始，按顺序点一点');
}

function showNogoSignal(): void {
  nogoPhase.value = pendingSignal;
  nogoSignalAt = performance.now();
  highlightIndex.value = -1;
  if (pendingSignal === 'green') {
    feedback.value = '绿灯！轻轻点一下';
    feedbackTone.value = 'good';
    scheduleRound(4000, () => {
      if (!roundResolved) {
        completeRound(false, undefined, '没关系，下一轮我们快一点点');
      }
    });
  } else {
    feedback.value = '红灯！停一停，先不点';
    feedbackTone.value = 'gentle';
    scheduleRound(1800, () => {
      if (!roundResolved) {
        completeRound(true, undefined, '等得真好，红灯没有点！');
      }
    });
  }
}

function buildNogoRound(): void {
  pendingSignal = Math.random() < 0.68 ? 'green' : 'red';
  nogoPhase.value = 'wait';
  highlightIndex.value = -1;
  feedback.value = '等一等，看信号';
  feedbackTone.value = 'idle';
  const delay = 1000 + Math.floor(Math.random() * 1200);
  scheduleRound(delay, showNogoSignal);
}

function buildRound(): void {
  clearRoundTimer();
  roundResolved = false;
  highlightIndex.value = -1;
  feedback.value = '';
  feedbackTone.value = 'idle';
  soundHint.value = '';
  cardSeed += 1;
  const mode = gameType.value;

  if (mode === 'memory_grid') {
    buildMemoryRound();
    return;
  }
  if (mode === 'schulte_grid') {
    buildSchulteRound();
    return;
  }
  if (mode === 'go_nogo') {
    buildNogoRound();
    return;
  }
  if (mode === 'sound_match') {
    const target =
      SOUND_ITEMS[Math.floor(Math.random() * SOUND_ITEMS.length)] ?? SOUND_ITEMS[0]!;
    targetWord.value = target.word;
    const count = difficultyLevel() === 1 ? 6 : difficultyLevel() === 2 ? 8 : 9;
    const others = shuffle(
      SOUND_ITEMS.filter((item) => item.word !== target.word),
    ).slice(0, count - 1);
    cards.value = shuffle([target, ...others]).map((item, index) => ({
      id: cardSeed * 100 + index,
      symbol: item.symbol,
      word: item.word,
    }));
    roundShownAt = performance.now();
    scheduleSpeak(500, `请找到${target.word}`);
    return;
  }

  // 找一找（find_symbol）以及兼容旧关卡形态
  const target =
    SYMBOL_POOL[Math.floor(Math.random() * SYMBOL_POOL.length)] ?? '🌟';
  targetSymbol.value = target;
  const others = shuffle(SYMBOL_POOL.filter((item) => item !== target)).slice(
    0,
    difficultyLevel() === 1 ? 5 : 8,
  );
  cards.value = shuffle([target, ...others]).map((symbol, index) => ({
    id: cardSeed * 100 + index,
    symbol,
  }));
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

function completeRound(
  success: boolean,
  reactionMs?: number,
  message?: string,
): void {
  if (!active.value || roundResolved) return;
  roundResolved = true;
  clearRoundTimer();
  if (success) {
    hits.value += 1;
    if (reactionMs !== undefined) {
      reactionList.value = [...reactionList.value, Math.max(0, Math.round(reactionMs))];
    }
    feedback.value =
      message ||
      ENCOURAGEMENTS[completedRounds.value % ENCOURAGEMENTS.length] ||
      '真棒！';
    feedbackTone.value = 'good';
  } else {
    feedback.value = message || '没关系，慢慢来，老师陪着你';
    feedbackTone.value = 'gentle';
  }
  completedRounds.value += 1;
  roundStates.value[completedRounds.value - 1] = success;
  highlightIndex.value = -1;
  if (completedRounds.value >= totalRounds.value) {
    scheduleRound(900, () => {
      void finishSession();
    });
    return;
  }
  scheduleRound(850, () => {
    if (!saving.value && active.value) {
      buildRound();
    }
  });
}

function markWrong(message: string): void {
  wrong.value += 1;
  feedback.value = message;
  feedbackTone.value = 'gentle';
}

function onPick(index: number): void {
  if (!active.value || paused.value || saving.value || roundResolved) return;
  const card = cards.value[index];
  if (!card) return;
  const reactionMs = performance.now() - roundShownAt;
  if (gameType.value === 'sound_match') {
    if (card.word === targetWord.value) {
      completeRound(true, reactionMs, `听到${targetWord.value}啦，真棒！`);
    } else {
      markWrong('再听一听，慢慢来，老师陪着你');
    }
    return;
  }
  if (card.symbol === targetSymbol.value) {
    completeRound(
      true,
      reactionMs,
      ENCOURAGEMENTS[completedRounds.value % ENCOURAGEMENTS.length],
    );
  } else {
    markWrong('再看看，慢慢来，老师陪着你');
  }
}

function onMemoryPick(index: number): void {
  if (!active.value || paused.value || saving.value || roundResolved) return;
  if (memoryPhase.value === 'show') {
    feedback.value = '先记住亮起来的卡片，等一会儿再点';
    feedbackTone.value = 'gentle';
    return;
  }
  const cell = memoryCells.value[index];
  if (!cell || cell.picked) return;
  if (cell.target) {
    cell.picked = true;
    memoryCells.value = [...memoryCells.value];
    highlightIndex.value = index;
    const left = memoryCells.value.filter((c) => c.target && !c.picked).length;
    if (left === 0) {
      completeRound(
        true,
        performance.now() - memoryAnswerStart,
        MEMORY_PRAISE[completedRounds.value % MEMORY_PRAISE.length],
      );
    } else {
      feedback.value = `找到一张啦，还剩下 ${left} 张`;
      feedbackTone.value = 'good';
    }
  } else {
    markWrong('这张刚才没有亮起来，再想一想');
  }
}

function onSchultePick(index: number): void {
  if (!active.value || paused.value || saving.value || roundResolved) return;
  const cell = schulteCells.value[index];
  if (!cell || cell.done) return;
  if (cell.value === schulteNext.value) {
    cell.done = true;
    schulteCells.value = [...schulteCells.value];
    highlightIndex.value = -1;
    if (schulteNext.value >= schulteTotal.value) {
      completeRound(
        true,
        performance.now() - schulteStartedAt,
        SCHULTE_PRAISE[completedRounds.value % SCHULTE_PRAISE.length],
      );
      return;
    }
    schulteNext.value += 1;
    feedback.value = `真棒，接下来找 ${schulteNext.value}`;
    feedbackTone.value = 'good';
  } else {
    markWrong(`再找找数字 ${schulteNext.value}，慢慢来`);
  }
}

function onNogoTap(): void {
  if (!active.value || paused.value || saving.value || roundResolved) return;
  if (nogoPhase.value === 'wait') {
    feedback.value = '等一等，看看会变成什么颜色';
    feedbackTone.value = 'gentle';
    return;
  }
  if (nogoPhase.value === 'green') {
    completeRound(true, performance.now() - nogoSignalAt, '反应真快，点得刚刚好！');
    return;
  }
  if (nogoPhase.value === 'red') {
    wrong.value += 1;
    completeRound(true, undefined, '红灯要停一停，下一轮我们慢慢来');
  }
}

function usePrompt(): void {
  if (!active.value || paused.value || saving.value) return;
  prompts.value += 1;
  const mode = gameType.value;
  if (mode === 'memory_grid') {
    if (memoryPhase.value === 'show') {
      feedback.value = '仔细看亮起来的卡片，记住它们的位置';
      feedbackTone.value = 'gentle';
      scheduleRound(1200, startMemoryAnswer);
      return;
    }
    const targetIndex = memoryCells.value.findIndex(
      (cell) => cell.target && !cell.picked,
    );
    if (targetIndex >= 0) {
      highlightIndex.value = targetIndex;
    }
    feedback.value = '在这里，慢慢看，轻轻点一下';
    feedbackTone.value = 'gentle';
    speak('在这里，慢慢来');
    return;
  }
  if (mode === 'schulte_grid') {
    const targetIndex = schulteCells.value.findIndex(
      (cell) => cell.value === schulteNext.value,
    );
    if (targetIndex >= 0) {
      highlightIndex.value = targetIndex;
    }
    feedback.value = `下一个是 ${schulteNext.value}，在这里`;
    feedbackTone.value = 'gentle';
    speak(`下一个是${schulteNext.value}`);
    return;
  }
  if (mode === 'sound_match') {
    soundHint.value = targetWord.value;
    feedback.value = '再听一遍，慢慢找';
    feedbackTone.value = 'gentle';
    speak(`再听一遍，${targetWord.value}`);
    return;
  }
  if (mode === 'go_nogo') {
    if (nogoPhase.value === 'wait') {
      showNogoSignal();
      feedback.value = '信号来啦，看清楚颜色哦';
      feedbackTone.value = 'gentle';
      return;
    }
    feedback.value =
      nogoPhase.value === 'green' ? '绿灯，轻轻点一下' : '红灯，停一停，先不点';
    feedbackTone.value = 'gentle';
    return;
  }
  const targetIndex = cards.value.findIndex(
    (card) => card.symbol === targetSymbol.value,
  );
  if (targetIndex === -1) return;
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
  clearRoundTimer();
  clearSpeakTimer();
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
  clearRoundTimer();
  clearSpeakTimer();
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
  if (session.playDesc && gameType.value !== 'sound_match') {
    speak(session.playDesc);
  }
});

onBeforeUnmount(() => {
  if (tickTimer !== undefined) window.clearInterval(tickTimer);
  clearRoundTimer();
  clearSpeakTimer();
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
            <p class="run-top__eyebrow">
              {{ toolLabel }} · {{ active.levelName }}
            </p>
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
          v-if="gameType === 'find_symbol'"
          :cards="cards"
          :disabled="paused || saving"
          :feedback="feedback"
          :feedback-tone="feedbackTone"
          :highlight-index="highlightIndex"
          :target-symbol="targetSymbol"
          @pick="onPick"
        />

        <section
          v-else-if="gameType === 'memory_grid'"
          class="game-stage"
          aria-label="记忆方格小游戏"
        >
          <div class="game-prompt glass-panel">
            <p class="game-prompt__hint">
              {{
                memoryPhase === 'show'
                  ? '看清楚，记住亮起来的小卡片'
                  : '点出刚才亮起来的小卡片'
              }}
            </p>
            <span class="child-pill child-pill--mint">
              <template v-if="memoryPhase === 'show'">记忆时间</template>
              <template v-else>还差 {{ memoryTargetsLeft }} 张</template>
            </span>
          </div>
          <div
            class="game-grid game-grid--memory"
            :class="{ 'game-grid--showing': memoryPhase === 'show' }"
            role="group"
            aria-label="记忆方格"
          >
            <button
              v-for="(cell, index) in memoryCells"
              :key="cell.id"
              :aria-label="`第 ${index + 1} 个格子`"
              :class="[
                `game-cell--tone-${index % 6}`,
                {
                  'is-found': memoryPhase === 'answer' && cell.picked,
                  'is-highlight': highlightIndex === index,
                  'is-target-show': memoryPhase === 'show' && cell.target,
                },
              ]"
              :disabled="paused || saving"
              class="game-cell game-cell--memory"
              type="button"
              @click="onMemoryPick(index)"
            >
              <span class="game-cell__symbol" aria-hidden="true">
                {{
                  memoryPhase === 'show'
                    ? cell.target
                      ? cell.symbol
                      : '·'
                    : cell.picked
                      ? cell.symbol
                      : '?'
                }}
              </span>
            </button>
          </div>
        </section>

        <section
          v-else-if="gameType === 'schulte_grid'"
          class="game-stage"
          aria-label="舒尔特方格小游戏"
        >
          <div class="game-prompt glass-panel">
            <p class="game-prompt__hint">按顺序点数字，下一个是</p>
            <div class="game-target-number">{{ schulteNext }}</div>
          </div>
          <div
            class="game-grid game-grid--schulte"
            :style="{
              gridTemplateColumns: `repeat(${schulteColumns}, minmax(88px, 130px))`,
            }"
            role="group"
            aria-label="数字方格"
          >
            <button
              v-for="(cell, index) in schulteCells"
              :key="cell.id"
              :aria-label="`数字 ${cell.value}`"
              :class="[
                `game-cell--tone-${index % 6}`,
                {
                  'is-found': cell.done,
                  'is-highlight': highlightIndex === index,
                },
              ]"
              :disabled="paused || saving"
              class="game-cell game-cell--number"
              type="button"
              @click="onSchultePick(index)"
            >
              <span class="game-cell__number">{{ cell.value }}</span>
            </button>
          </div>
        </section>

        <section
          v-else-if="gameType === 'sound_match'"
          class="game-stage"
          aria-label="听音辨图小游戏"
        >
          <div class="game-prompt glass-panel">
            <p class="game-prompt__hint">听一听，找出听到的东西</p>
            <BigButton tone="soft" @click="usePrompt">
              🔊 再听一遍
            </BigButton>
            <span v-if="soundHint" class="sound-hint">
              刚才听到的是：{{ soundHint }}
            </span>
          </div>
          <div
            class="game-grid game-grid--sound"
            role="group"
            aria-label="图片卡片"
          >
            <button
              v-for="(card, index) in cards"
              :key="card.id"
              :aria-label="`${card.word}`"
              :class="[
                `game-cell--tone-${index % 6}`,
                { 'is-highlight': highlightIndex === index },
              ]"
              :disabled="paused || saving"
              class="game-cell game-cell--sound"
              type="button"
              @click="onPick(index)"
            >
              <span class="game-cell__symbol" aria-hidden="true">
                {{ card.symbol }}
              </span>
              <span class="game-cell__word">{{ card.word }}</span>
            </button>
          </div>
        </section>

        <section
          v-else
          class="game-stage"
          aria-label="节奏红绿灯小游戏"
        >
          <div class="game-prompt glass-panel">
            <p class="game-prompt__hint">
              {{
                nogoPhase === 'wait'
                  ? '等一等，看到信号再行动'
                  : nogoPhase === 'green'
                    ? '绿灯亮了，轻轻点一下大按钮'
                    : '红灯亮了，停一停，先不要点'
              }}
            </p>
          </div>
          <button
            :class="[`nogo-signal--${nogoPhase}`, { 'is-paused': paused || saving }]"
            :disabled="paused || saving"
            class="nogo-signal"
            type="button"
            @click="onNogoTap"
          >
            <span class="nogo-signal__emoji" aria-hidden="true">
              {{
                nogoPhase === 'green'
                  ? '🟢'
                  : nogoPhase === 'red'
                    ? '🛑'
                    : '✨'
              }}
            </span>
            <span class="nogo-signal__text">
              {{
                nogoPhase === 'wait'
                  ? '等一等…'
                  : nogoPhase === 'green'
                    ? '点我！'
                    : '停一停'
              }}
            </span>
          </button>
        </section>

        <p
          v-if="gameType !== 'find_symbol'"
          :class="`game-feedback--${feedbackTone}`"
          aria-live="polite"
          class="game-feedback"
          role="status"
        >
          {{ feedback || defaultHint }}
        </p>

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

/* ===== 通用游戏区（记忆方格 / 舒尔特 / 听音辨图 / 红绿灯） ===== */
.game-stage {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  align-items: center;
}

.game-prompt {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  align-items: center;
  justify-content: center;
  width: min(680px, 100%);
  padding: var(--space-4) var(--space-5);
}

.game-prompt__hint {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-700);
}

.game-target-number {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 76px;
  height: 76px;
  padding: 0 var(--space-3);
  font-size: 44px;
  font-weight: 800;
  color: var(--aiep-purple-700);
  background: var(--block-cream);
  border: 2px solid var(--glass-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-1);
}

.game-grid {
  display: grid;
  gap: var(--space-4);
  justify-content: center;
  width: min(620px, 100%);
}

.game-grid--memory {
  grid-template-columns: repeat(3, minmax(88px, 132px));
}

.game-grid--sound {
  grid-template-columns: repeat(3, minmax(96px, 148px));
}

.game-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: center;
  justify-content: center;
  min-width: var(--tap-child-lg);
  min-height: 104px;
  padding: var(--space-2);
  cursor: pointer;
  border: 3px solid transparent;
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-1);
  transition:
    transform var(--dur-fast) var(--ease-soft),
    box-shadow var(--dur-fast) var(--ease-soft),
    border-color var(--dur-fast) var(--ease-soft),
    opacity var(--dur-fast) var(--ease-soft);
}

.game-cell:hover:not(:disabled) {
  box-shadow: var(--shadow-lift);
  transform: translateY(-2px);
}

.game-cell:active:not(:disabled) {
  transform: scale(0.97);
}

.game-cell:disabled {
  cursor: default;
  opacity: 0.72;
}

.game-cell--tone-0 {
  background: var(--block-sky);
}

.game-cell--tone-1 {
  background: var(--block-lavender);
}

.game-cell--tone-2 {
  background: var(--block-peach);
}

.game-cell--tone-3 {
  background: var(--block-mint);
}

.game-cell--tone-4 {
  background: var(--block-cream);
}

.game-cell--tone-5 {
  background: var(--block-blush);
}

.game-cell--memory.is-target-show {
  border-color: var(--aiep-purple-400);
  box-shadow: var(--shadow-purple);
  transform: scale(1.04);
}

.game-cell--memory.is-found,
.game-cell--number.is-found {
  border-color: var(--aiep-purple-400);
  opacity: 0.78;
}

.game-cell.is-highlight {
  border-color: var(--brand-purple);
  box-shadow: var(--shadow-purple);
}

.game-cell__symbol {
  font-size: 46px;
  line-height: 1;
  user-select: none;
}

.game-cell__number {
  font-size: 40px;
  font-weight: 800;
  line-height: 1;
  color: var(--ink-700);
  user-select: none;
}

.game-cell__word {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-500);
}

.game-cell--sound {
  min-height: 120px;
}

.sound-hint {
  padding: 6px 14px;
  font-size: 15px;
  font-weight: 700;
  color: var(--aiep-purple-700);
  background: var(--aiep-purple-100);
  border-radius: var(--radius-pill);
}

.nogo-signal {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-items: center;
  justify-content: center;
  width: min(320px, 80vw);
  height: min(320px, 70vw);
  cursor: pointer;
  border: 6px solid transparent;
  border-radius: 50%;
  box-shadow: var(--shadow-lift);
  transition:
    transform var(--dur-fast) var(--ease-soft),
    background var(--dur-fast) var(--ease-soft),
    border-color var(--dur-fast) var(--ease-soft);
}

.nogo-signal:active:not(:disabled) {
  transform: scale(0.97);
}

.nogo-signal--wait {
  background: var(--block-cream);
  border-color: var(--glass-border);
}

.nogo-signal--green {
  background: var(--block-mint);
  border-color: #34d399;
  box-shadow: 0 0 0 14px rgb(52 211 153 / 18%);
}

.nogo-signal--red {
  background: var(--block-blush);
  border-color: #f87171;
}

.nogo-signal.is-paused {
  cursor: default;
  opacity: 0.7;
}

.nogo-signal__emoji {
  font-size: 76px;
  line-height: 1;
}

.nogo-signal__text {
  font-size: 24px;
  font-weight: 800;
  color: var(--ink-700);
}

.game-feedback {
  min-height: 36px;
  padding: var(--space-2) var(--space-5);
  margin: 0;
  font-size: 19px;
  font-weight: 700;
  border-radius: var(--radius-pill);
  transition:
    background var(--dur-base) var(--ease-soft),
    color var(--dur-base) var(--ease-soft);
}

.game-feedback--idle {
  color: var(--ink-500);
  background: var(--glass-bg);
}

.game-feedback--good {
  color: var(--state-ok);
  background: var(--state-ok-bg);
}

.game-feedback--gentle {
  color: var(--state-info);
  background: var(--state-info-bg);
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

  .game-grid {
    gap: var(--space-3);
  }

  .game-grid--memory,
  .game-grid--sound {
    grid-template-columns: repeat(3, minmax(80px, 1fr));
  }

  .game-cell {
    min-height: 88px;
  }

  .game-cell__symbol {
    font-size: 36px;
  }

  .game-cell__number {
    font-size: 32px;
  }

  .run-reasons {
    grid-template-columns: 1fr;
  }

  .run-modal {
    padding: var(--space-5);
  }
}
</style>
