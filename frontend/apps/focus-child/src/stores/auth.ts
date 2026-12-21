import type { ChildMe, ChildOperator } from '#/api/child';
import type { LoginParams } from '#/api/core-auth';

import { computed, ref } from 'vue';

import { defineStore } from 'pinia';

import { getChildMeApi } from '#/api/child';
import { loginApi, logoutApi } from '#/api/core-auth';
import {
  clearChildCaches,
  getStoredToken,
  setStoredToken,
} from '#/utils/storage';

export const useAuthStore = defineStore('child-auth', () => {
  const token = ref(getStoredToken());
  const operator = ref<ChildOperator | null>(null);
  const tenantId = ref('');
  const tenantName = ref('');
  const childEnabled = ref(true);
  const idleLogoutMinutes = ref(10);
  const meLoaded = ref(false);

  const isLoggedIn = computed(() => Boolean(token.value));

  function setToken(next: string): void {
    token.value = next;
    setStoredToken(next);
  }

  async function fetchMe(): Promise<ChildMe> {
    const me = await getChildMeApi();
    operator.value = me.operator;
    tenantId.value = me.tenantId;
    tenantName.value = me.tenantName;
    childEnabled.value = me.childEnabled;
    idleLogoutMinutes.value =
      me.idleLogoutMinutes > 0 ? me.idleLogoutMinutes : 10;
    meLoaded.value = true;
    return me;
  }

  async function ensureMe(): Promise<ChildMe | null> {
    if (!token.value) return null;
    if (meLoaded.value) {
      return {
        childEnabled: childEnabled.value,
        idleLogoutMinutes: idleLogoutMinutes.value,
        operator: operator.value ?? {
          name: '',
          tenantId: tenantId.value,
          userId: '',
        },
        tenantId: tenantId.value,
        tenantName: tenantName.value,
      };
    }
    return fetchMe();
  }

  async function login(params: LoginParams): Promise<ChildMe> {
    const result = await loginApi(params);
    setToken(result.accessToken);
    try {
      const me = await fetchMe();
      if (!me.childEnabled) {
        clearSession();
        throw new Error('儿童端暂时没有开启，请先联系机构管理员');
      }
      return me;
    } catch (error) {
      clearSession();
      throw error;
    }
  }

  function clearSession(): void {
    token.value = '';
    setStoredToken('');
    operator.value = null;
    tenantId.value = '';
    tenantName.value = '';
    childEnabled.value = true;
    idleLogoutMinutes.value = 10;
    meLoaded.value = false;
    clearChildCaches();
  }

  async function logout(): Promise<void> {
    if (token.value) {
      await logoutApi();
    }
    clearSession();
  }

  return {
    childEnabled,
    clearSession,
    ensureMe,
    fetchMe,
    idleLogoutMinutes,
    isLoggedIn,
    login,
    logout,
    meLoaded,
    operator,
    tenantId,
    tenantName,
    token,
  };
});
