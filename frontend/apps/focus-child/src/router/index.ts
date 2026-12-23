import { createRouter, createWebHistory } from 'vue-router';

import { useAuthStore } from '#/stores/auth';
import OfflinePending from '#/views/OfflinePending.vue';
import TrainDone from '#/views/TrainDone.vue';
import TrainPrepare from '#/views/TrainPrepare.vue';
import TrainRun from '#/views/TrainRun.vue';

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      component: () => import('#/views/Login.vue'),
      name: 'login',
      path: '/login',
    },
    {
      component: () => import('#/views/DtxPlay.vue'),
      meta: { public: true },
      name: 'dtx',
      path: '/dtx',
    },
    {
      component: () => import('#/views/TaskHome.vue'),
      name: 'home',
      path: '/',
    },
    {
      component: () => import('#/views/AssessTask.vue'),
      name: 'assess',
      path: '/assess/:id',
    },
    {
      component: TrainPrepare,
      name: 'train-prepare',
      path: '/train/:planItemId',
    },
    {
      component: TrainRun,
      name: 'train-run',
      path: '/train/:planItemId/run',
    },
    {
      component: TrainDone,
      name: 'train-done',
      path: '/train/:planItemId/done',
    },
    {
      component: OfflinePending,
      name: 'offline',
      path: '/offline',
    },
    {
      component: () => import('#/views/Settings.vue'),
      name: 'settings',
      path: '/settings',
    },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior: () => ({ top: 0 }),
});

router.beforeEach(async (to) => {
  const auth = useAuthStore();
  if (to.name === 'dtx' || (to.meta as any)?.public) return true;
  if (to.name === 'login') {
    if (auth.isLoggedIn) {
      try {
        const me = await auth.ensureMe();
        if (me?.childEnabled) return { name: 'home' };
        auth.clearSession();
      } catch {
        auth.clearSession();
      }
    }
    return true;
  }
  if (!auth.isLoggedIn) {
    return {
      name: 'login',
      query:
        to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {},
    };
  }
  try {
    const me = await auth.ensureMe();
    if (!me?.childEnabled) {
      auth.clearSession();
      return { name: 'login' };
    }
    return true;
  } catch {
    auth.clearSession();
    return { name: 'login', query: { reason: 'expired' } };
  }
});

export default router;
