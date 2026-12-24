<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';
import { teacherApi } from '../api';
import {
  DIMS, dayLabel, observationStatusLabel, observationStatusTone, parseJson,
  sceneLabel, shortDate, strategySourceLabel,
} from '../utils';

const route = useRoute();
const router = useRouter();
const childId = computed(() => String(route.params.childId || ''));
const loading = ref(true);
const err = ref('');
const profile = ref<any>(readProfile());
const student = ref<any>(null);
const observations = ref<any[]>([]);
const strategies = ref<any[]>([]);
const tasks = ref<any[]>([]);
const itinerants = ref<any[]>([]);
const activeSection = ref<'obs' | 'cards' | 'tasks' | 'itinerant'>('obs');
const actionMsg = ref('');

function readProfile() {
  try { return JSON.parse(localStorage.getItem('focus-teacher-profile') || 'null'); } catch { return null; }
}
const sections = computed(() => [
  { key: 'obs' as const, label: '快评记录', count: observations.value.length },
  { key: 'cards' as const, label: '策略卡', count: strategies.value.length },
  { key: 'tasks' as const, label: '资源教室', count: tasks.value.length },
  { key: 'itinerant' as const, label: '巡回记录', count: itinerants.value.length },
]);
const avgDims = computed(() => DIMS.map((d) => {
  if (!observations.value.length) return { ...d, avg: 0 };
  const total = observations.value.reduce((sum, o) => sum + Number(o[d.key] || 0), 0);
  return { ...d, avg: Math.round((total / observations.value.length) * 10) / 10 };
}));
const dimsWithData = computed(() => observations.value.length > 0);
const sortedTasks = computed(() => [...tasks.value].sort((a, b) => `${a.planDate} ${a.startTime}`.localeCompare(`${b.planDate} ${b.startTime}`)));

function back() {
  if (window.history.length > 1) router.back();
  else void router.push('/students');
}
function goQuick() {
  void router.push({ path: '/quick', query: { childId: childId.value, childName: student.value?.childName || '' } });
}
function appendList(r: any): any[] {
  return parseJson<any[]>(r.appendJson, []);
}
async function useCard(c: any) {
  try {
    const r = await teacherApi(`/strategies/${c.id}/use`, 'POST');
    c.usedCount = r.usedCount ?? (Number(c.usedCount || 0) + 1);
    c.lastUsedAt = r.lastUsedAt || c.lastUsedAt;
    actionMsg.value = `已使用策略卡：${r.cardNo || c.cardNo}，累计使用 ${c.usedCount || 1} 次`;
    showToast('已记录策略使用');
  } catch (e: any) {
    actionMsg.value = e.message || '使用策略失败';
  }
}

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [students, obs, cards, taskList, itinerantList] = await Promise.all([
      teacherApi('/students'),
      teacherApi('/quick/list'),
      teacherApi('/strategies'),
      teacherApi('/tasks').catch(() => []),
      teacherApi('/itinerant/list').catch(() => []),
    ]);
    const found = (students || []).find((s: any) => String(s.childId) === childId.value);
    if (!found) { err.value = '未找到该负责学生，可能不在当前教师的负责范围内。'; return; }
    student.value = found;
    observations.value = (obs || []).filter((o: any) => String(o.childId) === childId.value);
    strategies.value = (cards || []).filter((c: any) => String(c.childId) === childId.value);
    tasks.value = (taskList || []).filter((t: any) => (t.childName && t.childName === found.childName) || (t.childNo && found.childNo && t.childNo === found.childNo));
    itinerants.value = (itinerantList || []).filter((i: any) => String(i.childId) === childId.value);
  } catch (e: any) {
    err.value = e.message || '加载失败';
  } finally {
    loading.value = false;
  }
}
onMounted(load);
</script>

<template>
  <div class="page" data-testid="student-detail-page">
    <header class="hero hero--detail">
      <button type="button" class="round-back" aria-label="返回" data-testid="student-detail-back" @click="back">
        <van-icon name="arrow-left" />
      </button>
      <div class="hero-kicker">学生档案 · {{ student?.childNo || '负责学生' }}</div>
      <h1>{{ student?.childName || '学生档案' }}</h1>
      <p>{{ student?.className || student?.childClass || '未分班' }} · 学校租户 {{ student?.schoolTenantId || '—' }} · 负责教师 {{ profile?.nickName || '教师' }}</p>
      <div v-if="student" class="hero-stats">
        <div class="hero-stat"><b>{{ observations.length }}</b><span>课堂快评</span></div>
        <div class="hero-stat"><b>{{ strategies.length }}</b><span>策略卡</span></div>
        <div class="hero-stat"><b>{{ tasks.length }}</b><span>资源教室</span></div>
        <div class="hero-stat"><b>{{ itinerants.length }}</b><span>巡回记录</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="err" class="card error-card">
        <div class="error-title">无法查看学生档案</div>
        <div class="muted">{{ err }}</div>
        <div class="btn-row" style="margin-top: 12px">
          <van-button size="small" type="primary" round @click="load">重试</van-button>
          <van-button size="small" plain round @click="router.push('/students')">返回学生列表</van-button>
        </div>
      </div>
      <div v-if="loading" class="loading-wrap"><van-loading size="24" vertical>正在加载学生档案…</van-loading></div>

      <template v-if="!loading && !err && student">
        <div class="card action-card">
          <div>
            <b>下一步课堂观察</b>
            <div class="muted small">30 秒完成五项课堂快评，支持离线暂存与幂等同步</div>
          </div>
          <van-button type="primary" size="small" round data-testid="student-detail-quick" @click="goQuick">开始快评</van-button>
        </div>

        <section class="card">
          <div class="section-head">
            <div>
              <div class="title">五维课堂表现</div>
              <div class="muted small">{{ dimsWithData ? `基于最近 ${observations.length} 次课堂快评的平均表现` : '暂无课堂快评数据' }}</div>
            </div>
            <span class="pill">1–5 分</span>
          </div>
          <div v-if="!dimsWithData" class="empty-inline">完成第一条课堂快评后，将在这里形成五维表现概览。</div>
          <div v-else class="dim-list">
            <div v-for="d in avgDims" :key="d.key" class="dim-row">
              <div class="dim-head"><span>{{ d.label }}</span><b>{{ d.avg.toFixed(1) }}</b></div>
              <div class="dim-track"><span :style="{ width: `${Math.max(4, (d.avg / 5) * 100)}%` }" /></div>
            </div>
          </div>
        </section>

        <div class="seg-tabs" role="tablist">
          <button
            v-for="sec in sections"
            :key="sec.key"
            type="button"
            class="seg-tab"
            :class="{ active: activeSection === sec.key }"
            role="tab"
            :aria-selected="activeSection === sec.key"
            :data-testid="'student-section-' + sec.key"
            @click="activeSection = sec.key"
          >
            {{ sec.label }}<span>{{ sec.count }}</span>
          </button>
        </div>

        <div v-if="actionMsg" class="notice-card notice-card--ok" data-testid="student-action-msg">{{ actionMsg }}</div>

        <template v-if="activeSection === 'obs'">
          <div v-if="!observations.length" class="card empty-card">
            <b>还没有课堂快评</b>
            <p class="muted">在课堂上完成一次 30 秒快评，记录会进入儿童 360 时间轴并供 IEP 阶段评量参考。</p>
            <van-button size="small" type="primary" round @click="goQuick">开始第一条快评</van-button>
          </div>
          <div v-for="o in observations" :key="o.id" class="card obs-card" data-testid="student-obs-item">
            <div class="row">
              <div class="row row--start"><b>{{ o.obsNo }}</b><span class="tag" :class="'tag--' + observationStatusTone(o.status)">{{ observationStatusLabel(o.status) }}</span></div>
              <span class="muted small">{{ shortDate(o.observedAt) }}</span>
            </div>
            <div class="meta-line">
              <span class="soft-tag">{{ sceneLabel(o.scene) }}</span>
              <span v-if="String(o.mode) === '2'" class="soft-tag soft-tag--warn">离线补传</span>
              <span v-else class="soft-tag">在线提交</span>
            </div>
            <div class="mini-score-row">
              <span v-for="d in DIMS" :key="d.key" class="mini-score">{{ d.short }} <b>{{ o[d.key] }}</b></span>
            </div>
            <div v-if="o.note" class="obs-note">备注：{{ o.note }}</div>
            <div v-if="o.reviewComment" class="review-note"><b>复核意见</b>{{ o.reviewComment }}</div>
          </div>
        </template>

        <template v-if="activeSection === 'cards'">
          <div v-if="!strategies.length" class="card empty-card">
            <b>暂无已确认策略卡</b>
            <p class="muted">IEP 短期目标生成的课堂适配策略卡确认后会出现在这里。</p>
            <van-button size="small" plain round @click="router.push('/strategies')">查看策略与工具包</van-button>
          </div>
          <div v-for="c in strategies" :key="c.id" class="card strategy-card" data-testid="student-strategy-card">
            <div class="row">
              <div><b>{{ c.cardNo }}</b><div class="muted small">{{ strategySourceLabel(c.source) }} · v{{ c.versionNo || 1 }}</div></div>
              <span class="pill">已确认</span>
            </div>
            <div class="strategy-grid">
              <div class="strategy-item"><span>视觉支持</span><p>{{ c.visualSupport || '—' }}</p></div>
              <div class="strategy-item"><span>任务分解</span><p>{{ c.taskBreakdown || '—' }}</p></div>
              <div class="strategy-item"><span>座位与环境</span><p>{{ c.seatEnv || '—' }}</p></div>
              <div class="strategy-item"><span>强化方式</span><p>{{ c.reinforcement || '—' }}</p></div>
              <div class="strategy-item"><span>退出标准</span><p>{{ c.exitCriteria || '—' }}</p></div>
              <div class="strategy-item"><span>快评建议</span><p>{{ c.quickEvalSuggest || '—' }}</p></div>
            </div>
            <div class="strategy-foot">
              <span class="muted small">已使用 {{ c.usedCount || 0 }} 次{{ c.lastUsedAt ? ` · 最近 ${shortDate(c.lastUsedAt)}` : '' }}</span>
              <van-button size="mini" type="primary" round :data-testid="'student-strategy-use-' + c.id" @click="useCard(c)">使用本策略</van-button>
            </div>
          </div>
        </template>

        <template v-if="activeSection === 'tasks'">
          <div v-if="!tasks.length" class="card empty-card">
            <b>暂无资源教室安排</b>
            <p class="muted">资源教室排课由学校管理员在排课管理中配置。</p>
          </div>
          <div v-else class="card task-detail-card">
            <div v-for="t in sortedTasks" :key="t.id" class="task-row task-row--detail">
              <div class="task-time">{{ t.startTime || '--:--' }}<span>{{ t.endTime || '--:--' }}</span></div>
              <div class="task-main">
                <b>{{ dayLabel(t.planDate) }} · {{ t.planDate }}</b>
                <span class="muted">{{ t.place || '资源教室' }} · {{ t.remark || '资源教室支持任务' }}</span>
              </div>
            </div>
          </div>
        </template>

        <template v-if="activeSection === 'itinerant'">
          <div v-if="!itinerants.length" class="card empty-card">
            <b>暂无巡回指导记录</b>
            <p class="muted">巡回指导教师可记录问题、建议与后续跟进计划。</p>
            <van-button size="small" plain round @click="router.push({ path: '/itinerant', query: { childId } })">新增巡回记录</van-button>
          </div>
          <div v-for="r in itinerants" :key="r.id" class="card itinerary-card" data-testid="student-itinerant-item">
            <div class="row">
              <b>{{ r.recordNo }}</b>
              <span class="tag" :class="String(r.status) === '1' ? 'tag--ok' : 'tag--warn'">{{ String(r.status) === '1' ? '已跟进' : '待跟进' }}</span>
            </div>
            <div class="muted small">{{ shortDate(r.visitAt) }} · {{ r.purposeTag || '融合教育巡回' }}</div>
            <div class="itinerary-block"><span>问题</span><p>{{ r.problem }}</p></div>
            <div class="itinerary-block"><span>建议</span><p>{{ r.suggestion }}</p></div>
            <div v-if="r.nextPlan" class="itinerary-block"><span>后续计划</span><p>{{ r.nextPlan }}</p></div>
            <div v-if="appendList(r).length" class="followup-list">
              <div class="followup-title">追加跟进（{{ appendList(r).length }}）</div>
              <div v-for="(a, idx) in appendList(r)" :key="idx" class="followup-item">
                <div class="muted small">{{ a.time }} · {{ a.operator || '教师' }}</div>
                <p>{{ a.problem }}</p>
                <p>建议：{{ a.suggestion }}</p>
                <p v-if="a.nextPlan">下一步：{{ a.nextPlan }}</p>
              </div>
            </div>
          </div>
        </template>
      </template>
    </div>
  </div>
</template>