import type { UserInfo } from '@vben/types';

import { requestClient } from '#/api/request';

interface PlusGetInfoResult {
  data?: {
    permissions?: string[];
    roles?: string[];
    user?: {
      avatar?: number | string;
      avatarUrl?: string;
      nickName?: string;
      remark?: string;
      userId?: number | string;
      userName?: string;
    };
  };
}

/**
 * 获取用户信息(Plus: /system/user/getInfo → data{user,roles,permissions}; avatar 为 OSS id,avatarUrl 为翻译后的地址)
 */
export async function getUserInfoApi() {
  const res = await requestClient.get<PlusGetInfoResult>(
    '/system/user/getInfo',
  );
  const data = res.data ?? {};
  const user = data.user ?? {};
  const userInfo: UserInfo = {
    userId: String(user.userId ?? ''),
    username: user.userName ?? '',
    realName: user.nickName ?? user.userName ?? '',
    avatar: user.avatarUrl ?? '',
    roles: data.roles ?? [],
    desc: user.remark ?? '',
    homePath: '/focus/workbench',
    token: '',
  };
  return userInfo;
}
