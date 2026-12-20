import { message } from 'ant-design-vue';

import { baseRequestClient, CLIENT_ID, requestClient } from '#/api/request';
import { encryptRequestBody } from '#/utils/crypto';

export namespace AuthApi {
  /** 登录接口参数(RuoYi-Vue-Plus: clientId + grantType + 验证码 uuid) */
  export interface LoginParams {
    username?: string;
    password?: string;
    code?: string;
    uuid?: string;
    tenantId?: string;
  }

  /** 登录接口返回值 */
  export interface LoginResult {
    accessToken: string;
  }

  /** 验证码返回值 */
  export interface CaptchaResult {
    /** 是否开启验证码 */
    captchaEnabled?: boolean;
    /** base64 图片 */
    img: string;
    uuid: string;
  }
}

/**
 * 获取验证码(Plus: GET /auth/code → R.data{captchaEnabled,uuid,img})
 */
export async function getCaptchaApi() {
  const res = await baseRequestClient.get<{ data?: AuthApi.CaptchaResult }>(
    '/auth/code',
  );
  return res.data ?? { captchaEnabled: false, img: '', uuid: '' };
}

/**
 * 登录(Plus: POST /auth/login → R.data.access_token,Sa-Token 原始 token,不带 Bearer 前缀)
 */
export async function loginApi(data: AuthApi.LoginParams) {
  // 后端 /auth/login 带 @ApiEncrypt,请求体必须加密并携带 encrypt-key 头
  const { body, encryptKey } = encryptRequestBody({
    clientId: CLIENT_ID,
    grantType: 'password',
    tenantId: '000000',
    ...data,
  });
  const res = await baseRequestClient.post<{
    code: number;
    data?: { access_token?: string };
    msg?: string;
  }>('/auth/login', body, {
    headers: { 'encrypt-key': encryptKey },
  });
  if (res.code !== 200 || !res.data?.access_token) {
    message.error(res.msg || '登录失败');
    throw new Error(res.msg || '登录失败');
  }
  return { accessToken: res.data.access_token } as AuthApi.LoginResult;
}

/**
 * 退出登录
 */
export async function logoutApi() {
  return baseRequestClient.post('/auth/logout');
}

/**
 * 获取用户权限码(Plus: /system/user/getInfo → data.permissions)
 */
export async function getAccessCodesApi() {
  const res = await requestClient.get<{ data?: { permissions?: string[] } }>(
    '/system/user/getInfo',
  );
  return res.data?.permissions ?? [];
}
