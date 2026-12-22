import type { RouteRecordStringComponent } from '@vben/types';

import { requestClient } from '#/api/request';

/** RuoYi /getRouters 返回的路由结构 */
interface RuoYiRouter {
  alwaysShow?: boolean;
  children?: RuoYiRouter[];
  component?: string;
  hidden?: boolean;
  meta?: {
    icon?: string;
    link?: null | string;
    noCache?: boolean;
    title?: string;
  };
  name?: string;
  path?: string;
  redirect?: string;
}

/** 与 apps/base-web/src/router/access.ts 中的 pageMap 保持同一来源 */
const pageMap = import.meta.glob('../../views/**/*.vue');

/** RuoYi 图标 → iconify 图标映射(未命中时使用默认图标) */
const iconMap: Record<string, string> = {
  audit: 'lucide:clipboard-check',
  basic: 'lucide:settings-2',
  block: 'lucide:shield-plus',
  book: 'lucide:notebook-pen',
  build: 'lucide:wrench',
  cache: 'lucide:database',
  code: 'lucide:code',
  case: 'lucide:folder-plus',
  chart: 'lucide:line-chart',
  child: 'lucide:smile',
  collab: 'lucide:share-2',
  config: 'lucide:settings-2',
  dashboard: 'lucide:layout-dashboard',
  delivery: 'lucide:hospital',
  dept: 'lucide:network',
  dict: 'lucide:book',
  druid: 'lucide:database',
  edit: 'lucide:pencil',
  edu: 'lucide:graduation-cap',
  eye: 'lucide:eye',
  flow: 'lucide:git-branch',
  followup: 'lucide:phone-call',
  form: 'lucide:clipboard-list',
  guide: 'lucide:compass',
  job: 'lucide:timer',
  kinder: 'lucide:school',
  list: 'lucide:list',
  logininfor: 'lucide:key-round',
  log: 'lucide:file-text',
  maternal: 'lucide:baby',
  menu: 'lucide:menu',
  message: 'lucide:message-square',
  metric: 'lucide:bar-chart-3',
  monitor: 'lucide:monitor',
  notice: 'lucide:megaphone',
  online: 'lucide:wifi',
  org: 'lucide:network',
  person: 'lucide:contact',
  peoples: 'lucide:users',
  pm: 'lucide:heart-handshake',
  post: 'lucide:id-card',
  referral: 'lucide:arrow-left-right',
  redis: 'lucide:database-zap',
  'redis-list': 'lucide:list-tree',
  report: 'lucide:file-bar-chart',
  risk: 'lucide:triangle-alert',
  role: 'lucide:users',
  rule: 'lucide:sliders-horizontal',
  screen: 'lucide:scan-search',
  server: 'lucide:server',
  swagger: 'lucide:file-code',
  system: 'lucide:settings',
  tool: 'lucide:hammer',
  tree: 'lucide:network',
  'tree-table': 'lucide:folder-tree',
  user: 'lucide:user',
  vaccine: 'lucide:syringe',
  women: 'lucide:ribbon',
  // 语义化菜单图标(两项目 iconMap 基线一致,见根 AGENTS.md 菜单图标规范)
  'admin-monitor': 'lucide:gauge',
  client: 'lucide:app-window',
  finish: 'lucide:check-check',
  instance: 'lucide:circle-play',
  model: 'lucide:shapes',
  'my-task': 'lucide:rocket',
  operlog: 'lucide:scroll-text',
  oss: 'lucide:upload',
  'oss-config': 'lucide:hard-drive',
  package: 'lucide:package',
  'process-definition': 'lucide:file-stack',
  purchase: 'lucide:shopping-cart',
  'purchase-apply': 'lucide:clipboard-pen-line',
  send: 'lucide:send',
  tenant: 'lucide:briefcase',
  'tenant-list': 'lucide:building-2',
  'test-flask': 'lucide:flask-conical',
  'test-form': 'lucide:file-pen-line',
  'test-interaction': 'lucide:mouse-pointer-click',
  'test-order': 'lucide:table-properties',
  'test-search': 'lucide:search',
  'test-table': 'lucide:table-2',
  'test-tree': 'lucide:git-fork',
  waiting: 'lucide:inbox',
  workflow: 'lucide:workflow',
  // 康教业务模块与二级页面语义图标
  'focus-child': 'lucide:smile',
  'focus-assess': 'lucide:clipboard-list',
  'focus-plan': 'lucide:notebook-pen',
  'focus-train': 'lucide:dumbbell',
  'focus-report': 'lucide:file-bar-chart',
  'focus-rescue': 'lucide:heart-handshake',
  'focus-dashboard': 'lucide:bar-chart-3',
  'focus-config': 'lucide:settings-2',
  'focus-audit': 'lucide:shield-check',
  'child-file': 'lucide:smile',
  consent: 'lucide:file-pen-line',
  grant: 'lucide:share-2',
  'assessment-list': 'lucide:clipboard-list',
  'plan-list': 'lucide:notebook-pen',
  'stage-review': 'lucide:clipboard-check',
  meeting: 'lucide:users',
  'train-plan': 'lucide:list-checks',
  schedule: 'lucide:calendar-days',
  session: 'lucide:history',
  observation: 'lucide:eye',
  'report-file': 'lucide:file-bar-chart',
  'rescue-record': 'lucide:heart-handshake',
  'service-log': 'lucide:file-text',
  settlement: 'lucide:wallet',
  'org-dashboard': 'lucide:bar-chart-3',
  workload: 'lucide:gauge',
  dimension: 'lucide:shapes',
  threshold: 'lucide:sliders-horizontal',
  level: 'lucide:gamepad-2',
  goal: 'lucide:target',
  template: 'lucide:file-stack',
  subject: 'lucide:book-open',
  toolbox: 'lucide:wrench',
  ai: 'lucide:sparkles',
  'ai-log': 'lucide:history',
};

function toPascalCase(input: string): string {
  return input
    .replaceAll(/[^\w]+/g, '-')
    .split('-')
    .filter(Boolean)
    .map((s) => s.charAt(0).toUpperCase() + s.slice(1))
    .join('');
}

/** 解析页面组件路径：支持 `a/b` 直指 `views/a/b.vue`，也兼容 `a/b` 指向 `views/a/b/index.vue`（返回带 /index 的组件路径） */
function resolvePageComponent(component: string): null | string {
  const normalized = component.replace(/^\//, '');
  if (`../../views/${normalized}.vue` in pageMap) {
    return normalized;
  }
  if (`../../views/${normalized}/index.vue` in pageMap) {
    return `${normalized}/index`;
  }
  return null;
}

function convertRouter(
  router: RuoYiRouter,
  parentName = '',
): null | RouteRecordStringComponent {
  const path = router.path ?? '';
  // RuoYi 按 path 生成 name，跨目录会重名（如围产/儿童都有 Record），拼父级名保证全局唯一
  const baseName =
    router.name && router.name !== ''
      ? toPascalCase(router.name)
      : toPascalCase(path || 'index');
  const name = parentName ? parentName + baseName : baseName;
  const children = (router.children ?? [])
    .map((child) => convertRouter(child, name))
    .filter((child): child is RouteRecordStringComponent => child !== null);

  const isLayout =
    router.component === 'Layout' ||
    router.component === 'ParentView' ||
    !router.component;

  let resolvedComponent = '';
  if (isLayout) {
    // 布局/分组节点:没有可用子页面则丢弃
    if (children.length === 0) return null;
  } else {
    // 页面节点:views 中没有对应组件则丢弃（支持目录 index.vue 自动解析）
    const resolved = router.component
      ? resolvePageComponent(router.component)
      : null;
    if (!resolved) return null;
    resolvedComponent = resolved;
  }

  const route: RouteRecordStringComponent = {
    name,
    path: path.startsWith('/') ? path : path || '/',
    // 布局/分组节点无页面组件,空字符串让 convertRoutes 跳过组件解析
    component: isLayout ? '' : resolvedComponent,
    meta: {
      icon: iconMap[router.meta?.icon ?? ''] ?? 'lucide:folder',
      title: router.meta?.title ?? name,
      ...(router.hidden ? { hideInMenu: true } : {}),
    },
    ...(children.length > 0 ? { children } : {}),
  };

  if (isLayout && router.redirect && router.redirect !== 'noRedirect') {
    route.redirect = router.redirect;
  }

  return route;
}

/**
 * 获取用户所有菜单(RuoYi: GET /getRouters → vben 后端动态路由格式)
 */
export async function getAllMenusApi() {
  const body = await requestClient.get<{ data?: RuoYiRouter[] }>(
    '/system/menu/getRouters',
  );
  const routers = body?.data ?? [];
  // RuoYi 一级菜单(类型C)会被包一层 path:'/' + component:'Layout' 的壳，
  // 直接挂到 vben Root(path '/') 下会嵌套出 '/' → '/' → 'home' 导致 404，这里拍平为顶层页面
  const flattened = routers.flatMap((router) => {
    if (
      router.component === 'Layout' &&
      router.path === '/' &&
      router.children &&
      router.children.length > 0
    ) {
      return router.children.map((child) => ({
        ...child,
        path: child.path?.startsWith('/') ? child.path : `/${child.path ?? ''}`,
      }));
    }
    return [router];
  });
  return flattened
    .map((router) => convertRouter(router))
    .filter((route): route is RouteRecordStringComponent => route !== null);
}
