<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';
import { teacherApi } from '../api';
import { queueAdd } from '../offlineQueue';
import {
  BEHAVIOR_TAGS, DIMS, nowDateTime, observationStatusLabel, observationStatusTone,
  sceneLabel, SCENES, shortDate,
} from '../utils';

const route = useRoute();
const router = useRouter();
const DRAFT_KEY = 'teacher_quick_draft';

const students = ref<any[]>([]);
const childId = ref(route.query.childId ? String(route.query.childId) : '');
const scene = ref('课堂');
const tags = ref<string[]>([]);
const note = ref('');
const scores = ref({ scoreAttention: 0, scoreEmotion: 0, scorePeer: 0, scoreTask: 0, scoreRule: 0 });
const recent = ref<any[]>([]);
const loading = ref(true);
const saving = ref(false);
const msg = ref('');
const msgTone = ref<'err' | 'ok' | ''>('');
const draftSavedAt = ref('');
const online = ref(typeof navigator === 'undefined' ? true : navigator.onLine);
let draftTimer: ReturnType<typeof setTimeout> | undefined;
function onOnline() { online.value = true; }
function onOffline() { online.value = false; }

const scoreWords = ['未评', '需支持', '需提示', '基本达成', '良好', '独立稳定'];
const allScored = computed(() => DIMS.every((d) => scores.value[d.key] >= 1 && scores.value[d.key] <= 5));
const scoredCount = computed(() => DIMS.filter((d) => scores.value[d.key] >= 1).length);
const selectedStudent = computed(() => students.value.find((s) => String(s.childId) === String(childId.value)));
const recentTop = computed(() => recent.value.slice(0, 3));

function clearDraft() {
  try { localStorage.removeItem(DRAFT_KEY); } catch { /* ignore */ }
  draftSavedAt.value = '';
}
function saveDraftSoon() {
  if (!scores.value || loading.value) return;
  if (draftTimer) clearTimeout(draftTimer);
  draftTimer = setTimeout(() => {
    try {
      const payload = { childId: childId.value, scene: scene.value, tags: tags.value, note: note.value, ...scores.value };
      if (!payload.childId && !payload.tags.length && !payload.note && !Object.values(scores.value).some(Boolean)) return;
      localStorage.setItem(DRAFT_KEY, JSON.stringify({ ...payload, savedAt: Date.now() }));
      draftSavedAt.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
    } catch { /* ignore */ }
  }, 350);
}
function restoreDraft() {
  if (route.query.childId) return;
  try {
    const raw = localStorage.getItem(DRAFT_KEY);
    if (!raw) return;
    const d = JSON.parse(raw);
    if (d.childId) childId.value = String(d.childId);
    if (d.scene) scene.value = String(d.scene);
    if (Array.isArray(d.tags)) tags.value = d.tags;
    if (d.note) note.value = String(d.note);
    for (const dim of DIMS) {
      if (d[dim.key]) (scores.value as any)[dim.key] = Number(d[dim.key]);
    }
    if (d.savedAt) {
      draftSavedAt.value = new Date(d.savedAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
      msgTone.value = 'ok';
      msg.value = '已恢复上次未提交的快评草稿';
    }
  } catch { /* ignore */ }
}
function pickScene(label: string) {
  scene.value = label;
}
function resetForm() {
  tags.value = [];
  note.value = '';
  scores.value = { scoreAttention: 0, scoreEmotion: 0, scorePeer: 0, scoreTask: 0, scoreRule: 0 };
  msg.value = '';
  msgTone.value = '';
  clearDraft();
  showToast('已清空评分与备注');
}
function setMsg(text: string, tone: 'err' | 'ok' | '' = 'err') {
  msg.value = text;
  msgTone.value = tone;
}

async function save() {
  online.value = typeof navigator === 'undefined' ? true : navigator.onLine;
  if (!childId.value) { setMsg('请选择学生'); return; }
  if (!allScored.value) { setMsg('五项课堂快评均为 1–5 必填'); return; }
  setMsg('', '');
  const payload = {
    childId: childId.value,
    childName: selectedStudent.value?.childName || String(route.query.childName || ''),
    scene: scene.value,
    tags: tags.value,
    note: note.value,
    ...scores.value,
    observedAt: nowDateTime(),
    mode: online.value ? 'online' : 'offline',
    syncKey: 'ui-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8),
  };
  saving.value = true;
  try {
    const data = await teacherApi('/quick', 'POST', payload);
    clearDraft();
    showToast('提交成功');
    setMsg('已提交 ' + data.obsNo + '，同步镜像观察记录（只读 source=5）', 'ok');
    void router.push('/queue');
  } catch (e: any) {
    if (!online.value || e.status === undefined || e.status >= 500) {
      await queueAdd({ ...payload, queuedAt: new Date().toISOString() });
      clearDraft();
      setMsg('当前离线，已写入 IndexedDB 离线队列，联网后可在消息页同步（syncKey 幂等）', 'ok');
      showToast('已离线保存');
    } else {
      setMsg(e.message || '提交失败', 'err');
    }
  } finally {
    saving.value = false;
  }
}

onMounted(async () => {
  window.addEventListener('online', onOnline);
  window.addEventListener('offline', onOffline);
  try {
    const [s, list] = await Promise.all([teacherApi('/students'), teacherApi('/quick/list').catch(() => [])]);
    students.value = s || [];
    recent.value = list || [];
  } catch (e: any) {
    setMsg(e.message || '加载失败', 'err');
  } finally {
    loading.value = false;
    restoreDraft();
  }
});

onBeforeUnmount(() => {
  window.removeEventListener('online', onOnline);
  window.removeEventListener('offline', onOffline);
  if (draftTimer) clearTimeout(draftTimer);
});

watch(
  () => JSON.stringify({ childId: childId.value, scene: scene.value, tags: tags.value, note: note.value, ...scores.value }),
  () => { if (!loading.value) saveDraftSoon(); },
);
</script>

<template>
  <div class="page" data-testid="quick-page">
    <header class="hero">
      <div class="row row--start">
        <div>
          <div class="hero-kicker">课堂观察 · 30 秒完成</div>
          <h1>课堂快评</h1>
          <p>五项 1–5 必填 · syncKey 幂等 · 离线自动入队</p>
        </div>
        <span class="hero-chip">{{ online ? '在线' : '离线暂存' }}</span>
      </div>
    </header>

    <div class="page-body">
      <div v-if="loading" class="loading-wrap"><van-loading size="24" vertical>正在加载负责学生…</van-loading></div>

      <template v-else>
        <div v-if="childId && selectedStudent" class="card selected-child-card">
          <div class="avatar avatar--sm">{{ (selectedStudent.childName || '学').slice(0, 1) }}</div>
          <div class="selected-child-main">
            <b>{{ selectedStudent.childName }}</b>
            <small>{{ selectedStudent.className || '未分班' }} · {{ selectedStudent.childNo }}</small>
          </div>
          <span class="pill">本次观察对象</span>
        </div>

        <div class="card">
          <div class="section-head">
            <div><div class="title">选择学生</div><div class="muted small">仅可评价本校负责学生范围</div></div>
          </div>
          <div v-if="!students.length" class="empty-inline">暂无负责学生，请联系资源教室管理员分配。</div>
          <van-radio-group v-model="childId" class="child-radio-list" data-testid="quick-child-group">
            <van-radio
              v-for="s in students"
              :key="s.childId"
              :name="String(s.childId)"
              class="child-option"
              :class="{ 'child-option--active': String(childId) === String(s.childId) }"
              :data-testid="'quick-child-' + s.childId"
            >
              <div class="child-option-inner">
                <span class="avatar avatar--xs">{{ (s.childName || '学').slice(0, 1) }}</span>
                <span class="child-option-main"><b>{{ s.childName }}</b><small>{{ s.className || '未分班' }} · {{ s.childNo || '—' }}</small></span>
              </div>
            </van-radio>
          </van-radio-group>
        </div>

        <div class="card">
          <div class="section-head">
            <div><div class="title">场景与行为标签</div><div class="muted small">选择观察发生的典型场景，可补充行为标签</div></div>
          </div>
          <div class="scene-chips">
            <button
              v-for="opt in SCENES"
              :key="opt.value"
              type="button"
              class="choice-chip"
              :class="{ active: scene === opt.label }"
              @click="pickScene(opt.label)"
            >{{ opt.label }}</button>
          </div>
          <van-field v-model="scene" label="场景" placeholder="如 课堂 / 课间 / 活动" data-testid="quick-scene" />
          <div class="field-label">行为标签（可多选）</div>
          <van-checkbox-group v-model="tags" class="tag-checkbox-group">
            <van-checkbox
              v-for="t in BEHAVIOR_TAGS"
              :key="t"
              :name="t"
              shape="square"
              class="tag-check"
              :class="{ 'tag-check--active': tags.includes(t) }"
              :data-testid="'quick-tag-' + t"
            >{{ t }}</van-checkbox>
          </van-checkbox-group>
        </div>

        <div class="card">
          <div class="section-head">
            <div><div class="title">五项评分</div><div class="muted small">1 需支持 · 3 需提示 · 5 独立稳定</div></div>
            <span class="pill" :class="{ 'pill--ok': allScored }">已评 {{ scoredCount }}/5</span>
          </div>
          <div v-for="dim in DIMS" :key="dim.key" class="score-row" :data-testid="'quick-row-' + dim.key">
            <div class="score-label">
              <span>{{ dim.label }}</span>
              <small>{{ dim.hint }}</small>
            </div>
            <div class="score-control">
              <van-rate
                v-model="(scores as any)[dim.key]"
                :count="5"
                :gutter="3"
                :data-testid="'quick-rate-' + dim.key"
              />
              <span class="score-word" :class="{ 'score-word--set': scores[dim.key] > 0 }">{{ scoreWords[scores[dim.key]] || '未评' }}</span>
            </div>
          </div>
          <van-field
            v-model="note"
            type="textarea"
            rows="2"
            maxlength="200"
            show-word-limit
            placeholder="课堂事实备注（可选），如：数学课小组活动需口头提示两次"
            data-testid="quick-note"
          />
          <div v-if="draftSavedAt" class="draft-tip">草稿已自动暂存在本机（{{ draftSavedAt }}）</div>
          <div
            v-if="msg"
            class="form-msg"
            :class="msgTone === 'ok' ? 'form-msg--ok' : 'form-msg--err'"
            data-testid="quick-msg"
          >{{ msg }}</div>
          <div class="btn-row" style="margin-top: 12px">
            <van-button plain round data-testid="quick-reset" @click="resetForm">清空重填</van-button>
            <van-button type="primary" round :loading="saving" data-testid="quick-submit" @click="save">提交课堂快评</van-button>
          </div>
          <p class="form-hint">提交后不可修改；如需更正，请在备注中注明「追加快评」。离线时自动存入 IndexedDB，联网后在消息页同步。</p>
        </div>

        <section class="card recent-card">
          <div class="section-head">
            <div><div class="title">最近课堂快评</div><div class="muted small">我提交的最近记录</div></div>
            <button type="button" class="text-btn" @click="router.push('/queue')">查看全部</button>
          </div>
          <div v-if="!recentTop.length" class="empty-inline">还没有课堂快评记录</div>
          <div v-for="o in recentTop" :key="o.id" class="recent-item">
            <div class="row">
              <b>{{ o.childName || '学生' }} · {{ sceneLabel(o.scene) }}</b>
              <span class="tag" :class="'tag--' + observationStatusTone(o.status)">{{ observationStatusLabel(o.status) }}</span>
            </div>
            <div class="muted small">{{ shortDate(o.observedAt) }} · {{ o.obsNo }}</div>
            <div class="mini-score-row">
              <span v-for="d in DIMS" :key="d.key" class="mini-score">{{ d.short }} <b>{{ o[d.key] }}</b></span>
            </div>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>