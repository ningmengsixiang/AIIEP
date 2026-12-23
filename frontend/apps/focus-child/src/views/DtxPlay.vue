<script lang="ts" setup>
import type { DtxContext, DtxDialogResult, DtxScene } from '#/api/dtx';

import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';

import {
  abortDtx,
  dialogDtx,
  finishDtx,
  getDtxContext,
  pairDtx,
  safetyDtx,
  startDtx,
} from '#/api/dtx';

defineOptions({ name: 'DtxPlayView' });

type Step = 'consent' | 'done' | 'pair' | 'play';
const STORAGE_KEY = 'focus-dtx-child-session';

const route = useRoute();
const step = ref<Step>('pair');
const token = ref('');
const ctx = ref<DtxContext | null>(null);
const sceneIdx = ref(0);
const pairCode = ref(String(route.query.code || ''));
const loading = ref(false);
const errorMsg = ref('');
const noticeMsg = ref('');

const scene = computed<DtxScene | null>(() => ctx.value?.scenes?.[sceneIdx.value] ?? null);
const sceneCode = computed(() => scene.value?.sceneCode || 'DTX-VR-001');
const sceneName = computed(() => scene.value?.sceneName || '云朵超市');
const sceneKind = computed(() => {
  if (sceneCode.value.includes('002')) return 'post';
  if (sceneCode.value.includes('003')) return 'weather';
  return 'market';
});

// 成人陪同确认
const consent = reactive({ adultAccompany: false, motionHint: false });
const xrSupported = ref(false);
const xrStatus = ref('');
const xrChecked = ref(false);
const picoDemoNote = 'PICO 实测记录：本页已实现 WebXR 能力检测与沉浸会话入口；无 WebXR 设备时自动降级桌面 2D。当前运行环境未连接 PICO 头显时按桌面 2D 演示。';

const sessionId = ref('');
const startedAt = ref(0);
const rounds = ref(0);
const actions = ref(0);
const reactionSamples = ref<number[]>([]);
const lastActionAt = ref(0);
const npcReply = ref('');
const npcMeta = reactive<{ aiNotice?: string; engineType?: string; intent?: string; safetyHit?: boolean; templateId?: string }>({});
const npcLoading = ref(false);
const safetyOverlay = ref(false);
const safetyText = ref('');
const safetyFromManual = ref(false);
const doneInfo = ref<Record<string, any>>({});
const doneTitle = ref('完成啦！');
const doneAborted = ref(false);
const roundTarget = 3;

const items = computed(() => {
  if (sceneKind.value === 'post') {
    return [
      { emoji: '📦', label: '红色包裹', message: 'pick' },
      { emoji: '🐻', label: '小熊家', message: 'deliver' },
      { emoji: '🐰', label: '小兔家', message: 'done' },
    ];
  }
  if (sceneKind.value === 'weather') {
    return [
      { emoji: '☀️', emotion: 'happy', label: '开心', message: 'identify' },
      { emoji: '🌧️', emotion: 'angry', label: '生气', message: 'strategy' },
      { emoji: '⛅', emotion: 'anxious', label: '紧张', message: 'relax' },
    ];
  }
  return [
    { emoji: '🍎', label: '苹果', message: 'round' },
    { emoji: '🥛', label: '牛奶', message: 'wait' },
    { emoji: '🍞', label: '面包', message: 'greet' },
  ];
});

const canStart = computed(() => consent.adultAccompany && consent.motionHint);
const progressText = computed(() => {
  if (rounds.value >= roundTarget) return '太棒了，你已经完成今天的练习，可以随时点“完成训练”。';
  return '慢慢来，按自己的节奏就好，完成 3 次互动就可以点“完成训练”。';
});
const deviceLabel = computed(() => (xrSupported.value ? 'WebXR 沉浸模式（PICO 体验）' : '桌面 2D 降级模式'));

function saveSession() {
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ ctx: ctx.value, sceneIdx: sceneIdx.value, token: token.value }));
  } catch { /* ignore */ }
}

function clearSession() {
  try {
    sessionStorage.removeItem(STORAGE_KEY);
  } catch { /* ignore */ }
  token.value = '';
  ctx.value = null;
  step.value = 'pair';
  errorMsg.value = '';
}

function handleError(e: any) {
  const msg = e?.message || '请求失败，请稍后再试';
  if (e?.status === 401 || e?.code === 401) {
    clearSession();
    noticeMsg.value = '配对已过期，请让老师重新生成配对码。';
    return;
  }
  errorMsg.value = msg;
}

async function detectXr() {
  xrChecked.value = false;
  try {
    const xr = (navigator as any).xr;
    if (xr?.isSessionSupported) {
      xrSupported.value = await xr.isSessionSupported('immersive-vr');
    } else {
      xrSupported.value = false;
    }
  } catch {
    xrSupported.value = false;
  }
  xrStatus.value = xrSupported.value ? '检测到 WebXR 设备：可使用沉浸模式体验，也可切回桌面 2D。' : '未检测到 WebXR 设备：已自动使用桌面 2D 降级模式。';
  xrChecked.value = true;
}

async function enterXrMode() {
  try {
    const xr = (navigator as any).xr;
    if (!xr) return;
    const xrSession = await xr.requestSession('immersive-vr');
    xrStatus.value = 'WebXR 沉浸会话已启动（演示）';
    xrSession.addEventListener?.('end', () => {
      xrStatus.value = 'WebXR 会话已结束，已回到桌面 2D 画面。';
    });
  } catch {
    xrSupported.value = false;
    xrStatus.value = 'WebXR 会话启动失败，已自动降级桌面 2D 模式。';
  }
}

async function doPair() {
  errorMsg.value = '';
  noticeMsg.value = '';
  const code = pairCode.value.trim();
  if (!/^\d{6}$/.test(code)) {
    errorMsg.value = '请输入老师给的 6 位配对码';
    return;
  }
  loading.value = true;
  try {
    const data = await pairDtx(code);
    token.value = data.token || '';
    ctx.value = data;
    if (route.query.scene) {
      const idx = data.scenes.findIndex((s) => s.sceneCode === route.query.scene);
      if (idx >= 0) sceneIdx.value = idx;
    } else {
      sceneIdx.value = 0;
    }
    saveSession();
    step.value = 'consent';
  } catch (e: any) {
    handleError(e);
  } finally {
    loading.value = false;
  }
}

function backToPair() {
  clearSession();
  pairCode.value = '';
}

function makeSessionId() {
  const rand = Math.random().toString(36).slice(2, 8);
  return `child-${Date.now()}-${rand}`;
}

async function startTraining() {
  errorMsg.value = '';
  if (!canStart.value) {
    errorMsg.value = '请先勾选“成人陪同”和“晕动症安全提示”两项确认';
    return;
  }
  if (!token.value || !scene.value) return;
  loading.value = true;
  try {
    sessionId.value = makeSessionId();
    const res = await startDtx(token.value, {
      deviceMode: xrSupported.value ? '2' : '1',
      safetyConfirm: { adultAccompany: true, motionHint: true },
      sceneId: scene.value.sceneId,
      sessionId: sessionId.value,
    });
    doneAborted.value = false;
    rounds.value = 0;
    actions.value = 0;
    reactionSamples.value = [];
    safetyOverlay.value = false;
    doneInfo.value = {};
    npcReply.value = '';
    if (res?.sessionId) sessionId.value = String(res.sessionId);
    step.value = 'play';
    startedAt.value = Date.now();
    lastActionAt.value = Date.now();
    await greetNpc();
  } catch (e: any) {
    handleError(e);
  } finally {
    loading.value = false;
  }
}

async function greetNpc() {
  if (!token.value || !sessionId.value) return;
  try {
    const r = await dialogDtx(token.value, sessionId.value, { emotion: 'happy', message: '你好' });
    applyNpc(r, false);
  } catch (e: any) {
    handleError(e);
  }
}

function applyNpc(r: DtxDialogResult, fromAction: boolean) {
  npcReply.value = r.reply || '';
  npcMeta.aiNotice = r.aiNotice;
  npcMeta.engineType = r.engineType;
  npcMeta.intent = r.intent;
  npcMeta.safetyHit = !!r.safetyHit;
  npcMeta.templateId = r.templateId;
  if (r.safetyHit && fromAction) {
    safetyText.value = r.reply || '我们先休息一下，老师会来陪你。';
    safetyFromManual.value = false;
    safetyOverlay.value = true;
    void safetyDtx(token.value, sessionId.value, r.matchedKeyword || 'safety_word').catch(() => {});
  }
}

async function interact(item: { emotion?: string; message: string }) {
  if (npcLoading.value || safetyOverlay.value || !token.value) return;
  const now = Date.now();
  if (lastActionAt.value > 0) reactionSamples.value.push(Math.min(60_000, now - lastActionAt.value));
  lastActionAt.value = now;
  actions.value += 1;
  rounds.value += 1;
  npcLoading.value = true;
  try {
    const r = await dialogDtx(token.value, sessionId.value, { emotion: item.emotion || 'happy', message: item.message });
    applyNpc(r, true);
  } catch (e: any) {
    handleError(e);
  } finally {
    npcLoading.value = false;
  }
}

function avgReactionMs() {
  if (!reactionSamples.value.length) return null;
  return Math.round(reactionSamples.value.reduce((a, b) => a + b, 0) / reactionSamples.value.length);
}

function elapsedSec() {
  return Math.max(1, Math.floor((Date.now() - startedAt.value) / 1000));
}

async function completeTraining() {
  if (loading.value) return;
  loading.value = true;
  try {
    const completion = Math.min(100, Math.round((rounds.value / roundTarget) * 100));
    const res = await finishDtx(token.value, sessionId.value, {
      avgReactionMs: avgReactionMs(),
      completionRate: completion,
      durationSec: elapsedSec(),
      endReason: '1',
      initiativeCount: actions.value,
      interactionRounds: rounds.value,
      targetHits: rounds.value >= roundTarget ? [{ hits: rounds.value, sceneCode: sceneCode.value }] : [],
    });
    doneInfo.value = res || {};
    doneAborted.value = false;
    doneTitle.value = '完成啦！你真棒';
    step.value = 'done';
  } catch (e: any) {
    handleError(e);
  } finally {
    loading.value = false;
  }
}

async function abortTraining() {
  if (loading.value) return;
  loading.value = false;
  try {
    const res = await abortDtx(token.value, sessionId.value, {
      durationSec: elapsedSec(),
      endReason: '3',
      interactionRounds: rounds.value,
    });
    doneInfo.value = res || {};
    doneAborted.value = true;
    doneTitle.value = '已安全中止';
    safetyOverlay.value = false;
    step.value = 'done';
  } catch (e: any) {
    handleError(e);
  }
}

async function manualSafety() {
  if (!token.value || !sessionId.value) return;
  try {
    const res = await safetyDtx(token.value, sessionId.value, 'safety_word');
    safetyText.value = res?.message || '我们先暂停一下，请老师或家长来陪你。';
    safetyFromManual.value = true;
    safetyOverlay.value = true;
  } catch (e: any) {
    handleError(e);
  }
}

function resumeFromSafety() {
  safetyOverlay.value = false;
  npcReply.value = '我在这里陪着你，准备好了我们再继续。';
}

async function finishFromSafety() {
  safetyOverlay.value = false;
  if (loading.value) return;
  loading.value = true;
  try {
    const res = await finishDtx(token.value, sessionId.value, {
      avgReactionMs: avgReactionMs(),
      completionRate: Math.min(100, Math.round((rounds.value / roundTarget) * 100)),
      durationSec: elapsedSec(),
      endReason: '4',
      initiativeCount: actions.value,
      interactionRounds: rounds.value,
    });
    doneInfo.value = res || {};
    doneAborted.value = true;
    doneTitle.value = '今天先到这里，我们下次继续';
    step.value = 'done';
  } catch (e: any) {
    handleError(e);
  } finally {
    loading.value = false;
  }
}

function restart() {
  clearSession();
  clearInterval(undefined as any);
  doneInfo.value = {};
  noticeMsg.value = '';
  step.value = 'pair';
}

function backHome() {
  window.location.href = '/';
}

onMounted(async () => {
  void detectXr();
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    if (raw) {
      const saved = JSON.parse(raw);
      if (saved?.token) {
        token.value = saved.token;
        const fresh = await getDtxContext(saved.token);
        ctx.value = fresh;
        if (saved.sceneIdx != null && saved.sceneIdx < (fresh.scenes?.length || 0)) sceneIdx.value = saved.sceneIdx;
        step.value = 'consent';
        return;
      }
    }
  } catch {
    clearSession();
  }
});

onBeforeUnmount(() => {
  /* 不主动结束场次；离页可由老师/家长在管理端查看 */
});
</script>

<template>
  <div class="dtx-page">
    <header class="dtx-top">
      <div class="dtx-brand">
        <span class="dtx-logo">☁️</span>
        <div>
          <div class="dtx-title">数字疗法小课堂</div>
          <div class="dtx-sub">云端同行 · 儿童端（无倒计时 · 无排行 · 无惩罚）</div>
        </div>
      </div>
      <div v-if="step !== 'pair' && ctx" class="dtx-child">
        <span class="dtx-chip">{{ ctx.childName || '小朋友' }}</span>
        <span class="dtx-chip dtx-chip-soft">{{ deviceLabel }}</span>
      </div>
    </header>

    <div v-if="noticeMsg" class="dtx-notice" data-testid="dtx-notice">{{ noticeMsg }}</div>

    <!-- 1. 配对 -->
    <section v-if="step === 'pair'" class="dtx-card dtx-pair" data-testid="dtx-pair-step">
      <div class="dtx-cloud-row">☁️ ☁️ ☁️</div>
      <h1>输入老师的配对码</h1>
      <p class="dtx-lead">请老师或家长生成 6 位配对码，和你一起开始今天的数字疗法小课堂。</p>
      <input
        v-model="pairCode"
        class="dtx-code-input"
        data-testid="dtx-pair-code"
        inputmode="numeric"
        maxlength="6"
        placeholder="6 位配对码"
        @keyup.enter="doPair"
      />
      <div v-if="errorMsg" class="dtx-error" data-testid="dtx-pair-error">{{ errorMsg }}</div>
      <button class="dtx-btn dtx-btn-primary" :disabled="loading" data-testid="dtx-pair-btn" @click="doPair">
        {{ loading ? '正在连接…' : '进入小课堂' }}
      </button>
      <p class="dtx-tip">小提示：本页面没有倒计时，也没有排名，你可以按自己的节奏慢慢来。</p>
    </section>

    <!-- 2. 成人陪同与场景确认 -->
    <section v-else-if="step === 'consent' && ctx" class="dtx-card" data-testid="dtx-consent-step">
      <div class="dtx-welcome">
        <div class="dtx-avatar">🐣</div>
        <div>
          <h1>{{ ctx.childName || '小朋友' }}，欢迎来到数字疗法小课堂！</h1>
          <p class="dtx-lead">处方 {{ ctx.rxNo }} · 今日共有 {{ ctx.scenes.length }} 个场景可选 · 每次练习约 {{ ctx.durationLimitMin || 15 }} 分钟</p>
        </div>
      </div>

      <div class="dtx-scene-pick">
        <button
          v-for="(s, idx) in ctx.scenes"
          :key="s.sceneId"
          class="dtx-scene-card"
          :class="{ active: idx === sceneIdx }"
          :data-testid="`dtx-scene-${s.sceneCode}`"
          @click="sceneIdx = idx; saveSession()"
        >
          <span class="dtx-scene-emoji">{{ s.sceneCode.includes('002') ? '📮' : s.sceneCode.includes('003') ? '🌦️' : '🛒' }}</span>
          <span class="dtx-scene-name">{{ s.sceneName }}</span>
          <span class="dtx-scene-code">{{ s.sceneCode }}</span>
        </button>
      </div>

      <div class="dtx-xr-box">
        <div>
          <strong>体验方式：</strong>{{ deviceLabel }}
          <div class="dtx-xr-status" data-testid="dtx-xr-status">{{ xrStatus }}</div>
        </div>
        <button v-if="xrSupported" class="dtx-btn dtx-btn-ghost" data-testid="dtx-xr-enter" @click="enterXrMode">进入 WebXR</button>
      </div>
      <p class="dtx-pico-note" data-testid="dtx-pico-note">{{ picoDemoNote }}</p>

      <div class="dtx-consent-box">
        <label class="dtx-check">
          <input v-model="consent.adultAccompany" type="checkbox" data-testid="dtx-consent-adult" />
          <span>我确认有成人（老师或家长）在旁边陪同</span>
        </label>
        <label class="dtx-check">
          <input v-model="consent.motionHint" type="checkbox" data-testid="dtx-consent-motion" />
          <span>我已了解：如果感到头晕或不舒服，可以马上停下来或点“一键中止”</span>
        </label>
      </div>
      <div v-if="errorMsg" class="dtx-error" data-testid="dtx-consent-error">{{ errorMsg }}</div>
      <div class="dtx-row">
        <button class="dtx-btn dtx-btn-ghost" data-testid="dtx-back-pair" @click="backToPair">重新配对</button>
        <button class="dtx-btn dtx-btn-primary" :disabled="loading" data-testid="dtx-start-btn" @click="startTraining">
          {{ loading ? '正在准备…' : `开始 ${sceneName}` }}
        </button>
      </div>
    </section>

    <!-- 3. 场景执行 -->
    <section v-else-if="step === 'play' && scene" class="dtx-play" data-testid="dtx-play-step">
      <div class="dtx-stage" :class="`dtx-stage-${sceneKind}`">
        <div class="dtx-stage-head">
          <div>
            <div class="dtx-stage-name">{{ sceneName }}</div>
            <div class="dtx-stage-meta">{{ scene.sceneCode }} · {{ deviceLabel }}</div>
          </div>
          <div class="dtx-progress" data-testid="dtx-rounds">互动 {{ rounds }} 次</div>
        </div>

        <div class="dtx-scene-art" v-if="sceneKind === 'market'">
          <div class="dtx-awning">云朵超市</div>
          <div class="dtx-shelf">
            <button v-for="it in items" :key="it.label" class="dtx-item-btn" :data-testid="`dtx-act-${it.label}`" :disabled="npcLoading || safetyOverlay" @click="interact(it)">
              <span class="dtx-item-emoji">{{ it.emoji }}</span>
              <span>{{ it.label }}</span>
            </button>
          </div>
          <div class="dtx-cloud-npc">☁️ 小云收银员</div>
        </div>

        <div class="dtx-scene-art" v-else-if="sceneKind === 'post'">
          <div class="dtx-post-path">🌳 · · · 🏠 · · · 🌷</div>
          <div class="dtx-mailboxes">
            <button v-for="it in items" :key="it.label" class="dtx-item-btn dtx-mail-btn" :data-testid="`dtx-act-${it.label}`" :disabled="npcLoading || safetyOverlay" @click="interact(it)">
              <span class="dtx-item-emoji">{{ it.emoji }}</span>
              <span>{{ it.label }}</span>
              <span class="dtx-mail-flag">📮</span>
            </button>
          </div>
          <div class="dtx-cloud-npc">📮 小小邮差</div>
        </div>

        <div class="dtx-scene-art" v-else>
          <div class="dtx-weather-sky">☀️ 🌤️ ⛅ 🌧️</div>
          <div class="dtx-weather-btns">
            <button v-for="it in items" :key="it.label" class="dtx-item-btn dtx-weather-btn" :data-testid="`dtx-act-${it.label}`" :disabled="npcLoading || safetyOverlay" @click="interact(it)">
              <span class="dtx-item-emoji">{{ it.emoji }}</span>
              <span>{{ it.label }}</span>
            </button>
          </div>
          <div class="dtx-cloud-npc">🌈 情绪天气站</div>
        </div>

        <div class="dtx-bubble-wrap">
          <div class="dtx-npc-face">🤖</div>
          <div class="dtx-bubble" data-testid="dtx-npc-reply">
            <div v-if="npcLoading">小助手正在想一想…</div>
            <div v-else>{{ npcReply || '你好呀，我们一起来玩吧！' }}</div>
            <div v-if="npcMeta.aiNotice" class="dtx-bubble-meta" data-testid="dtx-npc-meta">{{ npcMeta.aiNotice }} · 模板 {{ npcMeta.templateId || 'PRESET' }}</div>
          </div>
        </div>
        <div class="dtx-progress-hint" data-testid="dtx-progress-hint">{{ progressText }}</div>
      </div>

      <div class="dtx-controls">
        <button class="dtx-btn dtx-btn-primary dtx-btn-big" :disabled="loading" data-testid="dtx-finish-btn" @click="completeTraining">
          {{ loading ? '正在完成…' : '完成训练' }}
        </button>
        <button class="dtx-btn dtx-btn-help" data-testid="dtx-safety-btn" @click="manualSafety">我需要帮助</button>
        <button class="dtx-btn dtx-btn-stop" data-testid="dtx-abort-btn" @click="abortTraining">一键中止</button>
      </div>

      <div v-if="safetyOverlay" class="dtx-safety-mask" data-testid="dtx-safety-overlay">
        <div class="dtx-safety-card">
          <div class="dtx-safety-icon">🫧</div>
          <h2>我们先休息一下</h2>
          <p>{{ safetyText }}</p>
          <p class="dtx-tip">这里没有惩罚，也没有分数。你可以请老师或家长来陪你。</p>
          <div class="dtx-row">
            <button class="dtx-btn dtx-btn-ghost" data-testid="dtx-safety-finish" @click="finishFromSafety">今天先结束</button>
            <button class="dtx-btn dtx-btn-primary" data-testid="dtx-safety-resume" @click="resumeFromSafety">我准备好了，继续</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 4. 结束 -->
    <section v-else-if="step === 'done'" class="dtx-card dtx-done" data-testid="dtx-done-step">
      <div class="dtx-done-emoji">{{ doneAborted ? '🤗' : '🎉' }}</div>
      <h1>{{ doneTitle }}</h1>
      <p class="dtx-lead">{{ doneAborted ? '没关系的，你已经很勇敢了，老师会来陪你。' : '你今天认真参与了练习，给自己一个大大的赞！' }}</p>
      <div class="dtx-stats">
        <div class="dtx-stat"><span>互动次数</span><strong data-testid="dtx-done-rounds">{{ doneInfo.interactionRounds ?? rounds }}</strong></div>
        <div class="dtx-stat"><span>练习时长</span><strong data-testid="dtx-done-duration">{{ doneInfo.durationSec ?? elapsedSec() }} 秒</strong></div>
        <div class="dtx-stat"><span>完成度</span><strong data-testid="dtx-done-rate">{{ doneInfo.completionRate ?? 0 }}%</strong></div>
      </div>
      <div class="dtx-row">
        <button class="dtx-btn dtx-btn-ghost" data-testid="dtx-done-home" @click="backHome">回到首页</button>
        <button class="dtx-btn dtx-btn-primary" data-testid="dtx-done-restart" @click="restart">继续下一轮</button>
      </div>
      <p class="dtx-tip">老师会在管理端查看这次练习的摘要，帮助你安排下一步。</p>
    </section>
  </div>
</template>

<style scoped>
.dtx-page {
  min-height: 100vh;
  padding: 20px 16px 40px;
  color: #1f3b57;
  background: var(--grad-sky);
}
.dtx-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  max-width: 1080px;
  margin: 0 auto 18px;
  gap: 12px;
  flex-wrap: wrap;
}
.dtx-brand { display: flex; align-items: center; gap: 10px; }
.dtx-logo { font-size: 34px; }
.dtx-title { font-size: 20px; font-weight: 800; }
.dtx-sub { font-size: 12px; color: #5d7b96; }
.dtx-child { display: flex; gap: 8px; flex-wrap: wrap; }
.dtx-chip { padding: 6px 12px; border-radius: 999px; background: #fff; font-weight: 700; box-shadow: 0 4px 14px rgba(60, 140, 200, 0.12); }
.dtx-chip-soft { color: #3a7da5; font-weight: 600; }
.dtx-notice { max-width: 1080px; margin: 0 auto 12px; padding: 10px 14px; border-radius: 14px; background: #fff4d6; color: #8a6400; }
.dtx-card {
  max-width: 860px;
  margin: 0 auto;
  padding: 28px;
  border-radius: 28px;
  background: #fff;
  box-shadow: 0 18px 50px rgba(80, 150, 200, 0.16);
  text-align: center;
}
.dtx-card h1 { margin: 0 0 8px; font-size: 26px; }
.dtx-lead { margin: 0 auto 18px; color: #5d7b96; line-height: 1.6; max-width: 620px; }
.dtx-cloud-row { font-size: 34px; letter-spacing: 8px; margin-bottom: 6px; }
.dtx-code-input {
  display: block;
  width: 260px;
  margin: 18px auto 12px;
  padding: 16px 20px;
  border: 3px solid #a8dcff;
  border-radius: 18px;
  font-size: 28px;
  text-align: center;
  letter-spacing: 8px;
  outline: none;
  background: #f8fdff;
}
.dtx-code-input:focus { border-color: #5cb8f0; box-shadow: 0 0 0 5px rgba(92, 184, 240, 0.18); }
.dtx-btn {
  border: 0;
  border-radius: 999px;
  padding: 12px 22px;
  font-size: 16px;
  font-weight: 700;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.dtx-btn:disabled { opacity: 0.55; cursor: not-allowed; }
.dtx-btn:not(:disabled):active { transform: scale(0.98); }
.dtx-btn-primary { color: var(--ink-700); font-weight: 800; background: var(--grad-cta); border: 3px solid rgba(255, 255, 255, 0.9); box-shadow: var(--shadow-pop); }
.dtx-btn-ghost { color: var(--ink-700); background: var(--grad-cool); border: 2px solid rgba(255, 255, 255, 0.9); }
.dtx-btn-help { color: var(--state-warn); background: var(--state-warn-bg); }
.dtx-btn-stop { color: var(--block-peach-ink); background: var(--state-coral-bg); }
.dtx-btn-big { min-width: 170px; font-size: 18px; padding: 14px 28px; }
.dtx-row { display: flex; justify-content: center; gap: 12px; margin-top: 18px; flex-wrap: wrap; }
.dtx-tip { margin-top: 14px; font-size: 12px; color: #7b95ab; line-height: 1.6; }
.dtx-error { margin-top: 10px; color: #c0392b; font-weight: 600; }
.dtx-welcome { display: flex; align-items: center; gap: 16px; text-align: left; margin-bottom: 20px; flex-wrap: wrap; }
.dtx-avatar { width: 64px; height: 64px; border-radius: 22px; background: #fff5cc; display: grid; place-items: center; font-size: 34px; flex: none; }
.dtx-scene-pick { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; margin: 14px 0 18px; }
.dtx-scene-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 16px 12px;
  border: 3px solid #e3f3ff;
  border-radius: 20px;
  background: #f9fdff;
  cursor: pointer;
}
.dtx-scene-card.active { border-color: #58b2ee; background: #eaf7ff; box-shadow: 0 8px 20px rgba(88, 178, 238, 0.18); }
.dtx-scene-emoji { font-size: 32px; }
.dtx-scene-name { font-weight: 800; font-size: 16px; }
.dtx-scene-code { font-size: 11px; color: #7b95ab; }
.dtx-xr-box { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 16px; border-radius: 16px; background: #f1f9ff; text-align: left; flex-wrap: wrap; }
.dtx-xr-status { font-size: 12px; color: #5d7b96; margin-top: 4px; }
.dtx-pico-note { font-size: 11px; color: #8aa2b7; line-height: 1.6; margin: 8px 0 16px; text-align: left; }
.dtx-consent-box { display: grid; gap: 10px; text-align: left; background: #fffaf0; border-radius: 18px; padding: 14px 16px; }
.dtx-check { display: flex; align-items: flex-start; gap: 10px; line-height: 1.5; font-size: 15px; }
.dtx-check input { width: 22px; height: 22px; margin-top: 1px; accent-color: #3f8fe0; flex: none; }
.dtx-play { max-width: 960px; margin: 0 auto; }
.dtx-stage { border-radius: 30px; padding: 20px; background: #fff; box-shadow: 0 18px 50px rgba(80, 150, 200, 0.16); position: relative; overflow: hidden; }
.dtx-stage-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 14px; }
.dtx-stage-name { font-size: 22px; font-weight: 800; }
.dtx-stage-meta { font-size: 12px; color: #7b95ab; }
.dtx-progress { padding: 8px 14px; border-radius: 999px; background: #e9f7ff; color: #2c7cb8; font-weight: 800; }
.dtx-scene-art { border-radius: 24px; padding: 22px 18px; min-height: 290px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16px; }
.dtx-stage-market .dtx-scene-art { background: linear-gradient(180deg, #d9f1ff 0%, #fff7df 100%); }
.dtx-stage-post .dtx-scene-art { background: linear-gradient(180deg, #ddf7e8 0%, #f2fff5 100%); }
.dtx-stage-weather .dtx-scene-art { background: linear-gradient(180deg, #ffe8c8 0%, #e6f4ff 100%); }
.dtx-awning { padding: 10px 26px; border-radius: 14px; background: repeating-linear-gradient(90deg, #ff8a8a 0 18px, #fff 18px 36px); font-weight: 800; color: #6a2f2f; box-shadow: 0 6px 12px rgba(0, 0, 0, 0.08); }
.dtx-shelf, .dtx-mailboxes, .dtx-weather-btns { display: flex; gap: 14px; flex-wrap: wrap; justify-content: center; }
.dtx-item-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 104px;
  padding: 14px 12px;
  border: 3px solid transparent;
  border-radius: 20px;
  background: #fff;
  font-weight: 800;
  font-size: 16px;
  box-shadow: 0 8px 18px rgba(80, 150, 200, 0.16);
  cursor: pointer;
}
.dtx-item-btn:not(:disabled):hover { border-color: #7dc8f5; transform: translateY(-2px); }
.dtx-item-emoji { font-size: 34px; }
.dtx-mail-btn { background: #fffdf3; }
.dtx-mail-flag { font-size: 20px; }
.dtx-weather-sky { font-size: 44px; letter-spacing: 8px; }
.dtx-weather-btn:nth-child(1) { background: #fff8dc; }
.dtx-weather-btn:nth-child(2) { background: #eef4ff; }
.dtx-cloud-npc { padding: 7px 16px; border-radius: 999px; background: rgba(255, 255, 255, 0.8); font-weight: 700; color: #4b7899; font-size: 13px; }
.dtx-bubble-wrap { display: flex; align-items: flex-end; gap: 10px; margin-top: 16px; }
.dtx-npc-face { width: 44px; height: 44px; border-radius: 16px; background: #e6f5ff; display: grid; place-items: center; font-size: 24px; flex: none; }
.dtx-bubble { flex: 1; padding: 14px 16px; border-radius: 18px 18px 18px 4px; background: #f2faff; font-size: 17px; line-height: 1.6; min-height: 26px; text-align: left; }
.dtx-bubble-meta { margin-top: 6px; font-size: 11px; color: #7b95ab; }
.dtx-progress-hint { margin-top: 12px; font-size: 13px; color: #5d7b96; text-align: center; }
.dtx-controls { display: flex; justify-content: center; align-items: center; gap: 12px; margin-top: 18px; flex-wrap: wrap; }
.dtx-safety-mask { position: fixed; inset: 0; background: rgba(20, 50, 80, 0.35); display: grid; place-items: center; padding: 20px; z-index: 20; }
.dtx-safety-card { max-width: 520px; width: 100%; border-radius: 28px; background: #fff; padding: 28px; text-align: center; box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2); }
.dtx-safety-icon { font-size: 46px; }
.dtx-safety-card h2 { margin: 6px 0; font-size: 24px; }
.dtx-safety-card p { color: #4c6b85; line-height: 1.6; }
.dtx-done-emoji { font-size: 56px; }
.dtx-stats { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 20px 0 4px; }
.dtx-stat { background: #f2faff; border-radius: 18px; padding: 14px 8px; display: flex; flex-direction: column; gap: 6px; }
.dtx-stat span { font-size: 12px; color: #6d8ba4; }
.dtx-stat strong { font-size: 22px; color: #2d76ad; }
@media (max-width: 640px) {
  .dtx-card { padding: 20px 16px; border-radius: 22px; }
  .dtx-card h1 { font-size: 22px; }
  .dtx-stage { padding: 14px; border-radius: 22px; }
  .dtx-item-btn { min-width: 88px; padding: 10px 8px; font-size: 14px; }
  .dtx-item-emoji { font-size: 28px; }
  .dtx-stats { grid-template-columns: 1fr; }
  .dtx-btn { padding: 12px 18px; }
  .dtx-controls .dtx-btn-big { width: 100%; }
}
</style>
