<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { teacherApi } from '../api';
import { queueAll } from '../offlineQueue';
import { DIMS, dayLabel, sceneLabel, shortDate, shortTime, todayStr } from '../utils';

const router = useRouter();
const loading = ref(true);
const err = ref('');
const keyword = ref('');
const profile = ref<any>(readProfile());
const list = ref<any[]>([]);
const tasks = ref<any[]>([]);
const strategies = ref<any[]>([]);
const observations = ref<any[]>([]);
const pendingCount = ref(0);

function readProfile() {
  try { return JSON.parse(localStorage.getItem('focus-teacher-profile') || 'null'); } catch { return null; }
}

const greeting = computed(() => {
  const h = new Date().getHours();
  if (h < 11) return '早上好';
  if (h < 14) return '中午好';
  if (h < 18) return '下午好';
  return '晚上好';
});
const dateTitle = computed(() => {
  const d = new Date();
  const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][d.getDay()];
  return `${d.getMonth() + 1}月${d.getDate()}日 ${week}`;
});
const todayTasks = computed(() => tasks.value.filter((t) => String(t.planDate || '').slice(0, 10) === todayStr()));
const filteredStudents = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  if (!kw) return list.value;
  return list.value.filter((s) => [s.childName, s.className, s.childNo].some((v) => String(v || '').toLowerCase().includes(kw)));
});
const groupedTasks = computed(() => {
  const sorted = [...tasks.value].sort((a, b) => `${a.planDate || ''} ${a.startTime || ''}`.localeCompare(`${b.planDate || ''} ${b.startTime || ''}`));
  const map = new Map<string, any[]>();
  for (const t of sorted) {
    const d = String(t.planDate || '').slice(0, 10) || '未定日期';
    if (!map.has(d)) map.set(d, []);
    map.get(d)!.push(t);
  }
  return [...map.entries()].map(([date, items]) => ({ date, items }));
});

function latestObs(childId: unknown) {
  return observations.value.find((o) => String(o.childId) === String(childId));
}
function strategyCount(childId: unknown) {
  return strategies.value.filter((s) => String(s.childId) === String(childId)).length;
}
function tasksOfStudent(s: any) {
  return tasks.value.filter((t) => (t.childName && t.childName === s.childName) || (t.childNo && s.childNo && t.childNo === s.childNo));
}
function goQuick(s: any) {
  void router.push({ path: '/quick', query: { childId: String(s.childId), childName: s.childName || '' } });
}

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [me, students, taskList, cards, obs, pending] = await Promise.all([
      teacherApi('/me').catch(() => null),
      teacherApi('/students'),
      teacherApi('/tasks').catch(() => []),
      teacherApi('/strategies').catch(() => []),
      teacherApi('/quick/list').catch(() => []),
      queueAll(),
    ]);
    if (me) { profile.value = { ...(profile.value || {}), ...me }; localStorage.setItem('focus-teacher-profile', JSON.stringify(profile.value)); }
    list.value = students || [];
    tasks.value = taskList || [];
    strategies.value = cards || [];
    observations.value = obs || [];
    pendingCount.value = pending.length;
  } catch (e: any) {
    err.value = e.message || '加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}
onMounted(load);
</script>

<template>
  <div class="page" data-testid="students-page">
    <header class="hero hero--home">
      <div class="hero-kicker">融合教育 · 教师工作台</div>
      <h1>我的负责学生</h1>
      <p>{{ greeting }}，{{ profile?.nickName || '老师' }} · {{ dateTitle }} · 今日 {{ todayTasks.length }} 项资源教室安排</p>
      <div class="hero-stats">
        <div class="hero-stat"><b>{{ list.length }}</b><span>负责学生</span></div>
        <div class="hero-stat"><b>{{ todayTasks.length }}</b><span>今日安排</span></div>
        <div class="hero-stat"><b>{{ strategies.length }}</b><span>可用策略</span></div>
        <div class="hero-stat"><b>{{ observations.length }}</b><span>课堂快评</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="err" class="card error-card">
        <div class="error-title">数据加载失败</div>
        <div class="muted">{{ err }}</div>
        <van-button size="small" type="primary" round style="margin-top: 12px" @click="load">重新加载</van-button>
      </div>
      <div v-if="loading" class="loading-wrap"><van-loading size="24" vertical>正在加载工作台…</van-loading></div>

      <template v-if="!loading && !err">
        <div v-if="list.length" class="search-box">
          <van-icon name="search" />
          <input v-model="keyword" type="search" placeholder="搜索学生姓名 / 班级 / 编号" aria-label="搜索学生" />
          <button v-if="keyword" type="button" class="search-clear" aria-label="清空搜索" @click="keyword = ''"><van-icon name="cross" /></button>
        </div>

        <div v-if="!list.length" class="card empty-card" data-testid="teacher-students-empty">
          <div class="empty-emoji"><van-icon name="friends-o" /></div>
          <b>暂无负责学生</b>
          <p class="muted">请联系资源教室管理员在「教师快评 · 负责学生配置」中分配。</p>
        </div>

        <div v-for="s in filteredStudents" :key="s.id" class="card student-card" data-testid="teacher-student-card">
          <div class="student-card__head">
            <div class="avatar avatar--lg">{{ (s.childName || '学').slice(0, 1) }}</div>
            <div class="student-card__main">
              <div class="row row--start">
                <b class="student-name">{{ s.childName || ('儿童#' + s.childId) }}</b>
                <span class="pill">{{ s.className || s.childClass || '未分班' }}</span>
              </div>
              <div class="muted small">编号 {{ s.childNo || '-' }} · 学校租户 {{ s.schoolTenantId }}</div>
            </div>
          </div>

          <div v-if="latestObs(s.childId)" class="student-insight">
            <div class="row">
              <span class="insight-label">最近快评</span>
              <span class="muted small">{{ shortDate(latestObs(s.childId).observedAt) }} · {{ sceneLabel(latestObs(s.childId).scene) }}</span>
            </div>
            <div class="mini-score-row">
              <span v-for="d in DIMS" :key="d.key" class="mini-score">
                {{ d.short }} <b>{{ latestObs(s.childId)[d.key] }}</b>
              </span>
            </div>
          </div>
          <div v-else class="student-insight student-insight--empty">暂无课堂快评记录，可开始第一条课堂观察</div>

          <div class="student-card__tags">
            <span class="soft-tag">策略卡 {{ strategyCount(s.childId) }}</span>
            <span class="soft-tag">资源教室安排 {{ tasksOfStudent(s).length }}</span>
            <span v-if="pendingCount" class="soft-tag soft-tag--warn">待同步 {{ pendingCount }}</span>
          </div>

          <div class="student-card__actions">
            <van-button size="small" type="primary" round :data-testid="'student-quick-' + s.childId" @click="goQuick(s)">开始课堂快评</van-button>
            <van-button size="small" plain round :data-testid="'student-detail-' + s.childId" @click="router.push('/student/' + s.childId)">学生档案</van-button>
          </div>
        </div>

        <div v-if="list.length && !filteredStudents.length" class="card empty-card">
          <b>没有匹配的学生</b>
          <p class="muted">可更换关键词，或清空搜索查看全部负责学生。</p>
        </div>

        <section class="section-card" data-testid="teacher-task-section">
          <div class="section-head">
            <div>
              <div class="title">资源教室安排</div>
              <div class="muted small">共 {{ tasks.length }} 项 · 资源教室抽离课表（不绑定临床目标）</div>
            </div>
            <span class="pill">{{ todayTasks.length }} 项今日</span>
          </div>
          <div v-if="!tasks.length" class="empty-inline" data-testid="teacher-task-empty">暂无课堂任务</div>
          <div v-for="group in groupedTasks" :key="group.date" class="task-group">
            <div class="task-date">
              <span class="date-badge" :class="{ 'date-badge--today': dayLabel(group.date) === '今天' }">{{ dayLabel(group.date) }}</span>
              <span class="muted small">{{ group.date }}</span>
            </div>
            <div v-for="t in group.items" :key="t.id" class="task-row" data-testid="teacher-task-card">
              <div class="task-time">{{ t.startTime || '--:--' }}<span>{{ t.endTime || '--:--' }}</span></div>
              <div class="task-main">
                <b>{{ t.childName || '未分班学生' }}</b>
                <span class="muted">{{ t.place || '资源教室' }} · {{ t.remark || '资源教室支持任务' }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="shortcut-grid">
          <button type="button" class="shortcut-card" @click="router.push('/itinerant')">
            <span class="shortcut-icon"><van-icon name="location-o" /></span>
            <span class="shortcut-text"><b>巡回指导</b><small>记录问题、建议与后续跟进</small></span>
            <van-icon name="arrow" class="shortcut-arrow" />
          </button>
          <button type="button" class="shortcut-card" @click="router.push('/strategies')">
            <span class="shortcut-icon shortcut-icon--mint"><van-icon name="gift-o" /></span>
            <span class="shortcut-text"><b>策略与工具包</b><small>查看已确认策略卡与课堂支持物料</small></span>
            <van-icon name="arrow" class="shortcut-arrow" />
          </button>
        </section>

        <p class="scope-note">仅展示本校负责学生范围（DS25 InclusiveScope）· 数据按学校租户隔离</p>
      </template>
    </div>
  </div>
</template>