import { defineStore } from 'pinia';

import {
  getChildrenApi,
  getMeApi,
  loginApi,
  logoutApi,
  type ParentChild,
  type ParentProfile,
} from '#/api/parent';
import { clearToken, getToken, setToken } from '#/utils/token';

const ACTIVE_CHILD_KEY = 'focus_parent_active_child';

interface ParentState {
  token: string;
  profile: ParentProfile | null;
  children: ParentChild[];
  activeChildId: string | number | null;
  sessionLoaded: boolean;
}

export const useParentStore = defineStore('parent', {
  state: (): ParentState => ({
    token: getToken(),
    profile: null,
    children: [],
    activeChildId: localStorage.getItem(ACTIVE_CHILD_KEY) || null,
    sessionLoaded: false,
  }),
  getters: {
    activeChild(state): ParentChild | null {
      const target = state.activeChildId == null ? '' : String(state.activeChildId);
      return (
        state.children.find((c) => String(c.childId) === target) ||
        state.children[0] ||
        null
      );
    },
    unreadCount(): number {
      return 0;
    },
  },
  actions: {
    async login(phone: string, code: string, privacyAgreed: boolean, remember = false) {
      const res = await loginApi({ phone, code, privacyAgreed });
      setToken(res.token, remember);
      this.token = res.token;
      this.sessionLoaded = false;
      await this.fetchProfile();
      return res;
    },
    async fetchProfile() {
      this.profile = await getMeApi();
      if (!this.profile.primaryGuardian) {
        // 仍允许查看，仅用于展示
      }
      return this.profile;
    },
    async fetchChildren() {
      this.children = await getChildrenApi();
      if (this.children.length > 0) {
        const target = this.activeChildId == null ? '' : String(this.activeChildId);
        const exists = this.children.some((c) => String(c.childId) === target);
        if (!exists) {
          const primary = this.children.find((c) => c.isPrimary) || this.children[0];
          this.activeChildId = primary ? String(primary.childId) : null;
        }
        if (this.activeChildId) {
          localStorage.setItem(ACTIVE_CHILD_KEY, String(this.activeChildId));
        }
      } else {
        this.activeChildId = null;
        localStorage.removeItem(ACTIVE_CHILD_KEY);
      }
      return this.children;
    },
    async ensureSession(force = false) {
      if (this.token && this.sessionLoaded && !force) {
        return;
      }
      await this.fetchProfile();
      await this.fetchChildren();
      this.sessionLoaded = true;
    },
    setActiveChild(childId: number | string) {
      this.activeChildId = String(childId);
      localStorage.setItem(ACTIVE_CHILD_KEY, String(childId));
    },
    async logout() {
      try {
        if (this.token) {
          await logoutApi();
        }
      } catch {
        // 退出失败不阻塞本地清理
      }
      this.clear();
    },
    clear() {
      clearToken();
      this.token = '';
      this.profile = null;
      this.children = [];
      this.activeChildId = null;
      this.sessionLoaded = false;
      localStorage.removeItem(ACTIVE_CHILD_KEY);
    },
  },
});