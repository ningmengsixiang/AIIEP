export const CHILD_TOKEN_KEY = 'aiep_child_token';
export const LAST_TENANT_KEY = 'aiep_child_last_tenant';
export const TASKS_CACHE_KEY = 'aiep_child_tasks_cache';
export const TASKS_LOCAL_PREFIX = 'aiep_child_tasks_';
export const ASSESS_CACHE_PREFIX = 'aiep_child_assess_cache_';
export const TRAIN_DETAIL_CACHE_PREFIX = 'aiep_child_train_detail_';
export const TRAIN_ACTIVE_PREFIX = 'aiep_child_train_active_';
export const TRAIN_RESULT_PREFIX = 'aiep_child_train_result_';

export function getStoredToken(): string {
  try {
    return sessionStorage.getItem(CHILD_TOKEN_KEY) ?? '';
  } catch {
    return '';
  }
}

export function setStoredToken(token: string): void {
  try {
    if (token) {
      sessionStorage.setItem(CHILD_TOKEN_KEY, token);
    } else {
      sessionStorage.removeItem(CHILD_TOKEN_KEY);
    }
  } catch {
    // 浏览器禁用存储时只保留内存 token，主流程不受影响
  }
}

export function getLastTenant(): string {
  try {
    return localStorage.getItem(LAST_TENANT_KEY) ?? '';
  } catch {
    return '';
  }
}

export function setLastTenant(tenantId: string): void {
  try {
    if (tenantId) {
      localStorage.setItem(LAST_TENANT_KEY, tenantId);
    }
  } catch {
    // ignore
  }
}

/** 退出登录时清理本机儿童姓名与任务缓存（离线队列按操作人隔离保留） */
export function clearChildCaches(): void {
  try {
    sessionStorage.removeItem(TASKS_CACHE_KEY);
    const sessionKeys: string[] = [];
    for (let i = 0; i < sessionStorage.length; i += 1) {
      const key = sessionStorage.key(i);
      if (key?.startsWith(ASSESS_CACHE_PREFIX)) {
        sessionKeys.push(key);
      }
    }
    for (const key of sessionKeys) {
      sessionStorage.removeItem(key);
    }
    const localKeys: string[] = [];
    for (let i = 0; i < localStorage.length; i += 1) {
      const key = localStorage.key(i);
      if (
        key?.startsWith(TASKS_LOCAL_PREFIX) ||
        key?.startsWith(TRAIN_DETAIL_CACHE_PREFIX) ||
        key?.startsWith(TRAIN_ACTIVE_PREFIX) ||
        key?.startsWith(TRAIN_RESULT_PREFIX)
      ) {
        localKeys.push(key);
      }
    }
    for (const key of localKeys) {
      localStorage.removeItem(key);
    }
  } catch {
    // ignore
  }
}
