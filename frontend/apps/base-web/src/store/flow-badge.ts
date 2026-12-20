import type { MenuRecordRaw } from '@vben/types';

import { useAccessStore } from '@vben/stores';

import {
  getCcUnreadCountApi,
  getNotifyUnreadCountApi,
  getTodoTaskListApi,
} from '#/api/flowable';

/** 流程工作台菜单角标:待办/未读抄送/未读消息 + 我的流程汇总,轮询与操作后共用 */
const MY_FLOW_PATH = '/myflow';
const TODO_PATH = '/myflow/task-todo';
const CC_PATH = '/myflow/task-cc';
const NOTIFY_PATH = '/myflow/task-notify';

interface FlowBadgeCounts {
  cc: number;
  notify: number;
  todo: number;
}

let lastCounts: FlowBadgeCounts = { cc: 0, notify: 0, todo: 0 };
let lastParentMenu: MenuRecordRaw | undefined;
let refreshing = false;
let rerun = false;

function toBadge(count: number): string | undefined {
  if (count <= 0) return undefined;
  return count > 99 ? '99+' : String(count);
}

function applyBadge(menu: MenuRecordRaw | undefined, count: number): boolean {
  if (!menu) return false;
  const badge = toBadge(count);
  if (menu.badge === badge) return false;
  menu.badge = badge;
  menu.badgeType = 'normal';
  menu.badgeVariants = 'destructive';
  return true;
}

/** 目录菜单只显示红点,数量放在子菜单上 */
function applyDotBadge(
  menu: MenuRecordRaw | undefined,
  visible: boolean,
): boolean {
  if (!menu) return false;
  const badgeType = visible ? 'dot' : undefined;
  if (menu.badgeType === badgeType && !menu.badge) return false;
  menu.badge = undefined;
  menu.badgeType = badgeType;
  menu.badgeVariants = 'destructive';
  return true;
}

/**
 * 拉取计数并写入 accessMenus 的 badge。
 * 仅对当前用户存在的菜单(有权限)发起请求;先原地写字段,有变化时再整体替换数组触发菜单重渲染。
 */
export async function refreshFlowMenuBadges(): Promise<void> {
  if (refreshing) {
    rerun = true;
    return;
  }
  refreshing = true;
  try {
    const accessStore = useAccessStore();
    if (!accessStore.accessToken || accessStore.accessMenus.length === 0) {
      return;
    }
    const parentMenu = accessStore.getMenuByPath(MY_FLOW_PATH);
    if (!parentMenu) return;
    if (parentMenu !== lastParentMenu) {
      lastParentMenu = parentMenu;
      lastCounts = { cc: 0, notify: 0, todo: 0 };
    }

    const todoMenu = accessStore.getMenuByPath(TODO_PATH);
    const ccMenu = accessStore.getMenuByPath(CC_PATH);
    const notifyMenu = accessStore.getMenuByPath(NOTIFY_PATH);

    const [todoRes, ccRes, notifyRes] = await Promise.allSettled([
      todoMenu
        ? getTodoTaskListApi({ currentPage: 1, pageSize: 1 })
        : Promise.resolve(null),
      ccMenu ? getCcUnreadCountApi() : Promise.resolve(null),
      notifyMenu ? getNotifyUnreadCountApi() : Promise.resolve(null),
    ] as const);

    // 登出/切换账号后菜单已重建,丢弃过期结果
    if (
      !accessStore.accessToken ||
      accessStore.getMenuByPath(MY_FLOW_PATH) !== parentMenu
    ) {
      return;
    }

    if (todoRes.status === 'fulfilled' && todoRes.value) {
      lastCounts.todo = todoRes.value.total;
    }
    if (ccRes.status === 'fulfilled' && typeof ccRes.value === 'number') {
      lastCounts.cc = ccRes.value;
    }
    if (
      notifyRes.status === 'fulfilled' &&
      typeof notifyRes.value === 'number'
    ) {
      lastCounts.notify = notifyRes.value;
    }

    const changedList = [
      applyBadge(accessStore.getMenuByPath(TODO_PATH), lastCounts.todo),
      applyBadge(accessStore.getMenuByPath(CC_PATH), lastCounts.cc),
      applyBadge(accessStore.getMenuByPath(NOTIFY_PATH), lastCounts.notify),
      applyDotBadge(
        parentMenu,
        lastCounts.todo + lastCounts.cc + lastCounts.notify > 0,
      ),
    ];
    if (changedList.some(Boolean)) {
      accessStore.setAccessMenus([...accessStore.accessMenus]);
    }
  } finally {
    refreshing = false;
    if (rerun) {
      rerun = false;
      void refreshFlowMenuBadges();
    }
  }
}
