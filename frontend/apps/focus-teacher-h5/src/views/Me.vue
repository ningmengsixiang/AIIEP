<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showConfirmDialog, showToast } from 'vant';
import { clearToken, teacherApi } from '../api';
import { queueAll } from '../offlineQueue';
import { roleLabel } from '../utils';

const router = useRouter();
const loading = ref(true);
const profile = ref<any>(null);
const students = ref<any[]>([]);
const observations = ref<any[]>([]);
const strategies = ref<any[]>([]);
const itinerants = ref<any[]>([]);
const pendingCount = ref(0);
const unreadCount = ref(0);

const profileName = computed(() => profile.value?.nickName || profile.value?.username || '教师');
const roleText = computed(() => {
  const roles = profile.value?.roles;
  if (Array.isArray(roles) && roles.length) return roles.map((r: string) => roleLabel(r)).join(' · ');
  return '融合教育教师';
});
const stats = computed(() => [
  { label: '负责学生', value: students.value.length },
  { label: '课堂快评', value: observations.value.length },
  { label: '已确认策略', value: strategies.value.length },
  { label: '巡回记录', value: itinerants.value.length },
]);
function unreadStorage(): string[] {
  try { return JSON.parse(localStorage.getItem('teacher_read_notice_ids') || '[]'); } catch { return []; }
}
function back() {
  if (window.history.length > 1) router.back();
  else void router.push('/students');
}

async function load() {
  loading.value = true;
  try {
    const [me, st, obs, cards, its, pending, messages] = await Promise.all([
      teacherApi('/me'),
      teacherApi('/students').catch(() => []),
      teacherApi('/quick/list').catch(() => []),
      teacherApi('/strategies').catch(() => []),
      teacherApi('/itinerant/list').catch(() => []),
      queueAll(),
      teacherApi('/messages').catch(() => []),
    ]);
    profile.value = { ...(me || {}), ...(profile.value || {}) };
    if (me) localStorage.setItem('focus-teacher-profile', JSON.stringify(profile.value));
    students.value = st || [];
    observations.value = obs || [];
    strategies.value = cards || [];
    itinerants.value = its || [];
    pendingCount.value = pending.length;
    const read = unreadStorage().map(String);
    unreadCount.value = (messages || []).filter((m: any) => !read.includes(String(m.id))).length;
  } catch (e: any) {
    showToast(e.message || '加载失败');
  } finally {
    loading.value = false;
  }
}

async function logout() {
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '退出后将清除本机登录态与个人缓存；未同步的离线快评仍保留在本机。',
      confirmButtonText: '退出登录',
      cancelButtonText: '取消',
    });
  } catch { return; }
  clearToken();
  localStorage.removeItem('focus-teacher-profile');
  showToast('已退出登录');
  void router.replace('/login');
}

function clearDraft() {
  try { localStorage.removeItem('teacher_quick_draft'); } catch { /* ignore */ }
  showToast('已清除本机快评草稿');
}

onMounted(load);
</script>

<template>
  <div class="page" data-testid="me-page">
    <header class="hero hero--detail">
      <button type="button" class="round-back" aria-label="返回" @click="back"><van-icon name="arrow-left" /></button>
      <div class="hero-kicker">个人中心 · 教师账号</div>
      <h1>{{ profileName }}</h1>
      <p>{{ roleText }} · 学校租户 {{ profile?.tenantId || '—' }}</p>
      <div v-if="profile" class="hero-stats">
        <div v-for="s in stats" :key="s.label" class="hero-stat"><b>{{ s.value }}</b><span>{{ s.label }}</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="loading" class="loading-wrap"><van-loading size="24" vertical>正在加载个人信息…</van-loading></div>

      <template v-else>
        <section class="card profile-card">
          <div class="avatar avatar--xl">{{ profileName.slice(0, 1) }}</div>
          <div class="grow">
            <div class="row row--start">
              <b class="profile-name">{{ profileName }}</b>
              <span class="pill">教师端</span>
            </div>
            <div class="muted small">账号 {{ profile?.username || '—' }} · 学校租户 {{ profile?.tenantId || '—' }}</div>
            <div class="meta-line">
              <span v-for="r in (profile?.roles || [])" :key="r" class="soft-tag">{{ roleLabel(r) }}</span>
            </div>
          </div>
        </section>

        <section class="menu-card">
          <button type="button" class="menu-row" @click="router.push('/queue')">
            <span class="menu-icon"><van-icon name="envelop-o" /></span>
            <span class="menu-main"><b>消息与离线记录</b><small>离线快评 {{ pendingCount }} 条 · 未读消息 {{ unreadCount }} 条</small></span>
            <van-icon name="arrow" class="menu-arrow" />
          </button>
          <button type="button" class="menu-row" @click="router.push('/strategies')">
            <span class="menu-icon"><van-icon name="gift-o" /></span>
            <span class="menu-main"><b>策略与工具包</b><small>已确认策略卡 {{ strategies.length }} 张</small></span>
            <van-icon name="arrow" class="menu-arrow" />
          </button>
          <button type="button" class="menu-row" @click="router.push('/itinerant')">
            <span class="menu-icon"><van-icon name="location-o" /></span>
            <span class="menu-main"><b>巡回指导记录</b><small>累计 {{ itinerants.length }} 条 · 支持追加跟进与打印</small></span>
            <van-icon name="arrow" class="menu-arrow" />
          </button>
          <button type="button" class="menu-row" @click="router.push('/students')">
            <span class="menu-icon"><van-icon name="friends-o" /></span>
            <span class="menu-main"><b>我的负责学生</b><small>{{ students.length }} 名学生 · 资源教室安排与档案</small></span>
            <van-icon name="arrow" class="menu-arrow" />
          </button>
          <button type="button" class="menu-row" @click="clearDraft">
            <span class="menu-icon"><van-icon name="delete-o" /></span>
            <span class="menu-main"><b>清除本机快评草稿</b><small>仅清除未提交的本地草稿，不影响已提交记录</small></span>
            <van-icon name="arrow" class="menu-arrow" />
          </button>
        </section>

        <section class="card">
          <div class="section-head">
            <div><div class="title">数据范围与合规说明</div><div class="muted small">融合教育教师端 · 2.0 标准</div></div>
          </div>
          <ul class="info-list">
            <li>仅展示本校负责学生范围（DS25 InclusiveScope），数据按学校租户隔离。</li>
            <li>课堂快评只读回传学校租户与家长脱敏摘要，教师可查看复核意见。</li>
            <li>课堂快评与策略卡仅作教育支持参考，不构成医学诊断或治疗建议。</li>
            <li>离线快评保存在本机 IndexedDB，同步成功后自动移除并留痕。</li>
          </ul>
        </section>

        <van-button block plain round type="danger" class="logout-btn" data-testid="logout-btn" @click="logout">退出登录</van-button>
        <p class="scope-note">AI-IEP 融合教育教师端 v2.0 · 云端同行</p>
      </template>
    </div>
  </div>
</template>