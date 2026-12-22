import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router';

import { pinia } from '#/stores/index';
import { useParentStore } from '#/stores/parent';
import { getToken } from '#/utils/token';

import Login from '#/views/Login.vue';

const PlaceholderView = () => import('#/views/PlaceholderView.vue');

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/home' },
  {
    path: '/login',
    name: 'login',
    component: Login,
    meta: { title: '登录', public: true, hideTab: true },
  },
  {
    path: '/bind',
    name: 'bind',
    component: () => import('#/views/Bind.vue'),
    meta: { title: '绑定儿童' },
  },
  {
    path: '/home',
    name: 'home',
    component: () => import('#/views/Home.vue'),
    meta: { title: '首页', tab: 'home', requiresChild: true },
  },
  {
    path: '/task',
    name: 'task',
    component: PlaceholderView,
    meta: {
      title: '家庭任务',
      tab: 'task',
      requiresChild: true,
      icon: 'todo-list-o',
      phase: 'S9 · T32',
      description: '治疗师将从 IEP 短期目标下发居家训练任务，支持今日任务、打卡与治疗师点评。该功能将在下一版本开放。',
    },
  },
  {
    path: '/task/:id',
    name: 'task-detail',
    component: PlaceholderView,
    meta: {
      title: '任务详情与打卡',
      requiresChild: true,
      icon: 'records-o',
      phase: 'S9 · T32',
      description: '任务说明、示范内容、打卡表单与点评记录将在 T32 接入。',
    },
  },
  {
    path: '/library',
    name: 'library',
    component: PlaceholderView,
    meta: {
      title: '居家指导库',
      tab: 'library',
      icon: 'bookmark-o',
      phase: 'S9 · T33',
      description: '按专注、情绪、社交、语言、生活自理等维度筛选的居家干预指导内容，仅展示审核上架内容。',
    },
  },
  {
    path: '/library/:id',
    name: 'library-detail',
    component: PlaceholderView,
    meta: {
      title: '指导详情',
      icon: 'notes-o',
      phase: 'S9 · T33',
      description: '图文 / 短视频指导内容与步骤将在 T33 开放，仅只读浏览。',
    },
  },
  {
    path: '/supervision',
    name: 'supervision',
    component: PlaceholderView,
    meta: {
      title: '远程督导',
      requiresChild: true,
      icon: 'service-o',
      phase: 'S9 · T32',
      description: '发起督导预约申请，查看治疗师确认的时间与方式（电话 / 到店 / 线上会议），不做实时视频问诊。',
    },
  },
  {
    path: '/observation/new',
    name: 'observation-new',
    component: PlaceholderView,
    meta: {
      title: '家庭观察',
      requiresChild: true,
      icon: 'edit-o',
      phase: 'S9 · T33',
      description: '按模板回填居家观察（场景、时长、表现、情绪、照片），提交后进入观察记录，不进入评估分数。',
    },
  },
  {
    path: '/report',
    name: 'report',
    component: PlaceholderView,
    meta: {
      title: '成长报告',
      requiresChild: true,
      icon: 'chart-trending-o',
      phase: 'S9 · T34',
      description: '家长版阶段报告脱敏查看与在线签字确认将在 T34 开放。',
    },
  },
  {
    path: '/plan',
    name: 'plan',
    component: PlaceholderView,
    meta: {
      title: '训练计划',
      requiresChild: true,
      icon: 'guide-o',
      phase: 'S9 · T34',
      description: 'IEP / IRP 计划要点脱敏查看与签字确认将在 T34 开放，非主监护人仅可查看。',
    },
  },
  {
    path: '/screen/consent',
    name: 'screen-consent',
    component: PlaceholderView,
    meta: {
      title: '筛查说明与同意',
      requiresChild: true,
      icon: 'shield-o',
      phase: 'S10 · T35',
      description: '筛查非诊断说明、视频用途、保存期限与单独同意勾选将在 T35 开放。',
    },
  },
  {
    path: '/screen/capture',
    name: 'screen-capture',
    component: PlaceholderView,
    meta: {
      title: '拍摄采集',
      requiresChild: true,
      icon: 'video-o',
      phase: 'S10 · T35',
      description: '3 分钟亲子互动拍摄与光线 / 遮挡 / 人脸预检将在 T35 开放。',
    },
  },
  {
    path: '/screen/report/:id',
    name: 'screen-report',
    component: PlaceholderView,
    meta: {
      title: '筛查报告',
      requiresChild: true,
      icon: 'description-o',
      phase: 'S10 · T36',
      description: '三档提示、维度说明、下一步建议与固定声明将在 T36 开放，不展示诊断性表述。',
    },
  },
  {
    path: '/messages',
    name: 'messages',
    component: () => import('#/views/Messages.vue'),
    meta: { title: '消息中心' },
  },
  {
    path: '/me',
    name: 'me',
    component: () => import('#/views/Me.vue'),
    meta: { title: '我的', tab: 'me' },
  },
  {
    path: '/me/grants',
    name: 'grants',
    component: () => import('#/views/Grants.vue'),
    meta: { title: '授权中心' },
  },
  {
    path: '/me/privacy',
    name: 'privacy',
    component: () => import('#/views/Privacy.vue'),
    meta: { title: '隐私与账号' },
  },
];

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
});

router.beforeEach(async (to) => {
  const store = useParentStore(pinia);
  if (to.path === '/login') {
    return true;
  }
  const token = store.token || getToken();
  if (!token) {
    store.clear();
    return {
      path: '/login',
      query: to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {},
    };
  }
  if (!store.token) {
    store.token = token;
  }
  try {
    await store.ensureSession();
  } catch {
    store.clear();
    return { path: '/login', query: { reason: 'expired' } };
  }
  if (!store.profile?.privacyAgreed && to.path !== '/me/privacy') {
    return { path: '/me/privacy', query: { first: '1' } };
  }
  if (to.meta.requiresChild && store.children.length === 0) {
    return { path: '/bind' };
  }
  return true;
});

router.afterEach((to) => {
  document.title = `${String(to.meta.title || '家长端')} · 云端同行`;
});

export default router;