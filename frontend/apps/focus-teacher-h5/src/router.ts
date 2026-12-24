import { createRouter, createWebHashHistory } from 'vue-router';
import Login from './views/Login.vue';
import Students from './views/Students.vue';
import Quick from './views/Quick.vue';
import Strategies from './views/Strategies.vue';
import QueueMessages from './views/QueueMessages.vue';
import Itinerant from './views/Itinerant.vue';
import { getToken } from './api';
export const router = createRouter({
  history: createWebHashHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', redirect: '/students' },
    { path: '/login', component: Login, meta: { public: true, hideTab: true } },
    { path: '/students', component: Students, meta: { title: '我的负责学生', tab: 'students' } },
    { path: '/student/:childId', component: () => import('./views/StudentDetail.vue'), meta: { title: '学生档案', tab: 'students' } },
    { path: '/quick', component: Quick, meta: { title: '课堂快评', tab: 'quick' } },
    { path: '/strategies', component: Strategies, meta: { title: '策略与工具包', tab: 'strategies' } },
    { path: '/queue', component: QueueMessages, meta: { title: '消息与离线', tab: 'queue' } },
    { path: '/itinerant', component: Itinerant, meta: { title: '巡回指导', tab: 'itinerant' } },
    { path: '/me', component: () => import('./views/Me.vue'), meta: { title: '个人中心', hideTab: true } },
    { path: '/:pathMatch(.*)*', redirect: '/students' },
  ],
});
router.beforeEach((to) => {
  if (!to.meta.public && !getToken()) return { path: '/login', query: to.query };
  if (to.path === '/login' && getToken()) return '/students';
  return true;
});