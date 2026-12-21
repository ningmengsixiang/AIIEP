<script lang="ts" setup>
import { onBeforeUnmount, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import CloudBackdrop from '#/components/CloudBackdrop.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { applyMotionPreference } from '#/utils/preferences';

defineOptions({ name: 'App' });

const IDLE_CHECK_MS = 15_000;
const ACTIVITY_EVENTS = [
  'keydown',
  'mousedown',
  'pointerdown',
  'scroll',
  'touchstart',
];

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

let idleTimer: number | undefined;
let lastActivityAt = Date.now();
let expiringIdle = false;

function touchActivity(): void {
  lastActivityAt = Date.now();
}

async function expireIdleSession(): Promise<void> {
  if (expiringIdle) return;
  expiringIdle = true;
  try {
    await auth.logout();
    offline.reset();
    if (route.name !== 'login') {
      await router.replace({ name: 'login', query: { reason: 'idle' } });
    }
  } finally {
    expiringIdle = false;
  }
}

function checkIdle(): void {
  if (!auth.isLoggedIn) return;
  const idleMs = Math.max(1, auth.idleLogoutMinutes) * 60_000;
  if (Date.now() - lastActivityAt >= idleMs) {
    void expireIdleSession();
  }
}

function handleVisibilityChange(): void {
  if (!document.hidden) checkIdle();
}

function handleOnline(): void {
  offline.setOnline(true);
  if (auth.isLoggedIn && offline.pendingCount > 0) {
    void offline.syncPending();
  }
}

function handleOffline(): void {
  offline.setOnline(false);
}

function handleStorageChange(): void {
  applyMotionPreference();
}

watch(
  () => auth.operator?.userId,
  (userId) => {
    if (userId) {
      offline.loadQueue();
    } else {
      offline.reset();
    }
  },
  { immediate: true },
);

watch(
  () => auth.token,
  (token) => {
    if (token) {
      lastActivityAt = Date.now();
    }
  },
);

onMounted(() => {
  applyMotionPreference();
  offline.setOnline(navigator.onLine);
  for (const eventName of ACTIVITY_EVENTS) {
    window.addEventListener(eventName, touchActivity, { passive: true });
  }
  window.addEventListener('online', handleOnline);
  window.addEventListener('offline', handleOffline);
  window.addEventListener('storage', handleStorageChange);
  document.addEventListener('visibilitychange', handleVisibilityChange);
  idleTimer = window.setInterval(checkIdle, IDLE_CHECK_MS);
});

onBeforeUnmount(() => {
  for (const eventName of ACTIVITY_EVENTS) {
    window.removeEventListener(eventName, touchActivity);
  }
  window.removeEventListener('online', handleOnline);
  window.removeEventListener('offline', handleOffline);
  window.removeEventListener('storage', handleStorageChange);
  document.removeEventListener('visibilitychange', handleVisibilityChange);
  if (idleTimer !== undefined) {
    window.clearInterval(idleTimer);
  }
});
</script>

<template>
  <CloudBackdrop />
  <div class="app-shell">
    <RouterView />
  </div>
</template>
