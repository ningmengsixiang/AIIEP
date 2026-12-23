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
  routes: [
    { path: '/', redirect: '/students' },
    { path: '/login', component: Login, meta: { public: true } },
    { path: '/students', component: Students },
    { path: '/quick', component: Quick },
    { path: '/strategies', component: Strategies },
    { path: '/queue', component: QueueMessages },
    { path: '/itinerant', component: Itinerant },
  ],
});
router.beforeEach((to) => { if (!to.meta.public && !getToken()) return '/login'; return true; });
