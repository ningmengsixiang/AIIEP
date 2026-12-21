import { ApiError, CLIENT_ID, request } from '#/api/request';
import { encryptRequestBody } from '#/utils/crypto';

export interface CaptchaResult {
  captchaEnabled: boolean;
  img: string;
  uuid: string;
}

export interface LoginParams {
  code?: string;
  password: string;
  tenantId: string;
  username: string;
  uuid?: string;
}

export interface LoginResult {
  accessToken: string;
}

interface LoginResponse {
  access_token?: string;
}

interface CaptchaResponse {
  captchaEnabled?: boolean;
  img?: string;
  uuid?: string;
}

/** 图形验证码（按机构验证码配置返回是否开启） */
export async function getCaptchaApi(): Promise<CaptchaResult> {
  const data = await request<CaptchaResponse>('/auth/code', {
    skipAuth: true,
  });
  return {
    captchaEnabled: Boolean(data?.captchaEnabled),
    img: data?.img ?? '',
    uuid: data?.uuid ?? '',
  };
}

/** 登录：沿用 POST /auth/login，body 加密方式与管理端 base-web 一致 */
export async function loginApi(params: LoginParams): Promise<LoginResult> {
  const { body, encryptKey } = encryptRequestBody({
    clientId: CLIENT_ID,
    grantType: 'password',
    ...params,
  });
  const data = await request<LoginResponse>('/auth/login', {
    body,
    headers: { 'encrypt-key': encryptKey },
    method: 'POST',
    skipAuth: true,
  });
  if (!data?.access_token) {
    throw new ApiError('登录没有成功，请再试一次', 400);
  }
  return { accessToken: data.access_token };
}

/** 退出登录（失败不阻断本地清会话） */
export async function logoutApi(): Promise<void> {
  try {
    await request('/auth/logout', { method: 'POST' });
  } catch {
    // 本地会话仍按退出处理
  }
}
