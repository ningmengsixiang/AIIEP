<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';
import { getToken, teacherApi, UNAUTHORIZED_EVENT } from './api';
import TabIcon from './components/TabIcon.vue';
import { queueCount, QUEUE_CHANGED_EVENT } from './offlineQueue';

const route = useRoute();
const router = useRouter();

const tabs = [
  { path: '/students', key: 'students', label: '学生', full: '我的负责学生', icon: 'students' as const },
  { path: '/quick', key: 'quick', label: '快评', full: '课堂快评', icon: 'quick' as const },
  { path: '/strategies', key: 'strategies', label: '策略', full: '策略与工具包', icon: 'strategies' as const },
  { path: '/queue', key: 'queue', label: '消息', full: '消息与离线记录', icon: 'queue' as const },
  { path: '/itinerant', key: 'itinerant', label: '巡回', full: '巡回指导', icon: 'itinerant' as const },
];

const profile = ref<any>(readCachedProfile());
const online = ref(typeof navigator === 'undefined' ? true : navigator.onLine);
const pendingCount = ref(0);
const unreadCount = ref(0);

function readCachedProfile() {
  try { return JSON.parse(localStorage.getItem('focus-teacher-profile') || 'null'); } catch { return null; }
}
function readIds(): string[] {
  try { return JSON.parse(localStorage.getItem('teacher_read_notice_ids') || '[]'); } catch { return []; }
}

const showTab = computed(() => route.path !== '/login' && !route.meta.hideTab);
const activeKey = computed(() => String(route.meta.tab || (route.path === '/students' ? 'students' : '')));
const showProfileFab = computed(() => route.path !== '/login' && route.path !== '/me' && !route.path.startsWith('/student/') && Boolean(getToken()));
const profileName = computed(() => profile.value?.nickName || profile.value?.username || '教师');
const avatarText = computed(() => profileName.value.slice(0, 1));
const badgeCount = computed(() => pendingCount.value + unreadCount.value);

async function refreshPending() {
  try { pendingCount.value = await queueCount(); } catch { pendingCount.value = 0; }
}

async function refreshUnread() {
  if (!getToken()) { unreadCount.value = 0; return; }
  try {
    const messages = await teacherApi('/messages');
    const read = readIds();
    unreadCount.value = (messages || []).filter((m: any) => !read.includes(String(m.id))).length;
  } catch { unreadCount.value = 0; }
}

async function loadProfile() {
  if (!getToken()) return;
  try {
    const me = await teacherApi('/me');
    profile.value = { ...(profile.value || {}), ...me };
    localStorage.setItem('focus-teacher-profile', JSON.stringify(profile.value));
  } catch { /* 未授权由 teacherApi 统一处理 */ }
}

async function onOnline() {
  online.value = true;
  if (pendingCount.value > 0) showToast('网络已恢复，可前往消息页同步离线快评');
}
function onOffline() { online.value = false; }
function onQueueChanged() { void refreshPending(); }
function onMessagesRead() { void refreshUnread(); }
function onUnauthorized() {
  if (route.path !== '/login') void router.replace({ path: '/login', query: { reason: 'expired' } });
}

function goProfile() { void router.push('/me'); }
function goTab(path: string) { if (route.path !== path) void router.push(path); }

onMounted(() => {
  window.addEventListener('online', onOnline);
  window.addEventListener('offline', onOffline);
  window.addEventListener(QUEUE_CHANGED_EVENT, onQueueChanged);
  window.addEventListener('teacher-messages-read', onMessagesRead);
  window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
  if (getToken()) {
    void loadProfile();
    void refreshPending();
    void refreshUnread();
  }
});
watch(() => route.path, (p) => {
  if (!getToken()) return;
  void refreshPending();
  if (p === '/queue' || p === '/me' || p === '/students') void refreshUnread();
  if (p === '/login') { profile.value = readCachedProfile(); pendingCount.value = 0; unreadCount.value = 0; }
});
onBeforeUnmount(() => {
  window.removeEventListener('online', onOnline);
  window.removeEventListener('offline', onOffline);
  window.removeEventListener(QUEUE_CHANGED_EVENT, onQueueChanged);
  window.removeEventListener('teacher-messages-read', onMessagesRead);
  window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
});
</script>

<template>
  <div class="phone" :class="{ 'phone--no-tab': !showTab }">
    <div v-if="!online && route.path !== '/login'" class="offline-bar" data-testid="teacher-offline-bar">
      <span class="offline-dot" />当前处于离线状态 · 快评可先保存到离线队列，联网后可在消息页同步
    </div>
    <router-view v-slot="{ Component }">
      <transition name="page-fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>

    <button
      v-if="showProfileFab"
      type="button"
      class="profile-fab"
      aria-label="个人中心"
      data-testid="teacher-profile-fab"
      @click="goProfile"
    >
      <span class="profile-fab__avatar">{{ avatarText }}</span>
      <span class="profile-fab__name">{{ profileName }}</span>
    </button>

    <nav v-if="showTab" class="tabbar" aria-label="教师端主导航" data-testid="teacher-tabbar">
      <button
        v-for="t in tabs"
        :key="t.path"
        type="button"
        class="tab"
        :class="{ active: activeKey === t.key }"
        :data-testid="'tab-' + t.key"
        :aria-label="t.full"
        :aria-current="activeKey === t.key ? 'page' : undefined"
        @click="goTab(t.path)"
      >
        <span class="ico">
          <TabIcon :name="t.icon" />
          <span
            v-if="t.key === 'queue' && badgeCount > 0"
            class="tab-badge"
            :class="{ 'tab-badge--warn': pendingCount > 0 }"
            data-testid="tab-badge"
          >{{ badgeCount > 99 ? '99+' : badgeCount }}</span>
        </span>
        <span class="lbl">{{ t.label }}</span>
      </button>
    </nav>
  </div>
</template>