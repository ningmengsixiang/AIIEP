import type { RouteRecordRaw } from 'vue-router';

import { preferences } from '@vben/preferences';

/** 工作台：需登录但不做角色过滤（staticRoutes，登录后由权限守卫挂载到 Root 下） */
const routes: RouteRecordRaw[] = [
  {
    component: () => import('#/views/dashboard/workspace/index.vue'),
    meta: {
      affixTab: true,
      icon: 'lucide:layout-dashboard',
      order: -1,
      title: '工作台',
    },
    name: 'Home',
    path: preferences.app.defaultHomePath,
  },
];

export default routes;
