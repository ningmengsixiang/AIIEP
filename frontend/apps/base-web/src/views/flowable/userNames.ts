import { ref } from 'vue';

import { getTaskUsersApi } from '#/api/flowable';

const nameMap = ref<Map<string, string>>(new Map());
let loading: Promise<void> | undefined;

/** 流程人员名称映射:用户 ID → 用户名称(昵称),页面加载一次全局缓存 */
export function useFlowUserNames() {
  loading ??= getTaskUsersApi()
    .then((users) => {
      nameMap.value = new Map(
        users.map((user) => [user.userId, user.nickName || user.userId]),
      );
    })
    .catch(() => {});
  return {
    nameOf(userId?: null | string) {
      return userId ? (nameMap.value.get(userId) ?? userId) : '';
    },
  };
}
