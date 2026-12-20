/**
 * 该文件可自行根据业务逻辑进行调整
 *
 * 适配 RuoYi 后端:
 * - 成功码为 200(RuoYi AjaxResult.code)
 * - 数据字段不固定(list 为 rows/total,getRouters 为 data,getInfo 无包裹),统一返回 body
 * - 错误信息字段为 msg
 * - 401 直接重新认证(RuoYi 无 refresh token 机制)
 */
import type { RequestClientOptions } from '@vben/request';

import { useAppConfig } from '@vben/hooks';
import { preferences } from '@vben/preferences';
import {
  authenticateResponseInterceptor,
  defaultResponseInterceptor,
  errorMessageResponseInterceptor,
  RequestClient,
} from '@vben/request';
import { useAccessStore } from '@vben/stores';

import { message } from 'ant-design-vue';

import { useAuthStore } from '#/store';

const { apiURL } = useAppConfig(import.meta.env, import.meta.env.PROD);

/** PC 端默认客户端(sys_client 表内置),登录与后续请求必须一致,否则后端判 401 */
export const CLIENT_ID = 'e5cd7e4891bf95d1d19206ce24a7b32e';

function createRequestClient(baseURL: string, options?: RequestClientOptions) {
  const client = new RequestClient({
    ...options,
    baseURL,
  });

  let isReAuthenticating = false;

  /**
   * 重新认证逻辑
   */
  async function doReAuthenticate() {
    if (isReAuthenticating) return;
    isReAuthenticating = true;
    try {
      console.warn('Access token is invalid or expired. ');
      const accessStore = useAccessStore();
      const authStore = useAuthStore();
      accessStore.setAccessToken(null);
      // RuoYi 无 refresh token，401 一律回登录页并带回跳地址
      await authStore.logout();
    } finally {
      isReAuthenticating = false;
    }
  }

  function formatToken(token: null | string) {
    return token ? `Bearer ${token}` : null;
  }

  // 请求头处理
  client.addRequestInterceptor({
    fulfilled: async (config) => {
      const accessStore = useAccessStore();

      config.headers.Authorization = formatToken(accessStore.accessToken);
      config.headers.clientid = CLIENT_ID;
      config.headers['Accept-Language'] = preferences.app.locale;
      return config;
    },
  });

  // RuoYi 认证失败返回的是 HTTP 200 + body.code=401,需在业务码层拦截并回登录页
  client.addResponseInterceptor({
    fulfilled: async (response) => {
      if ((response?.data as any)?.code === 401) {
        await doReAuthenticate();
        throw new Error((response.data as any)?.msg || '认证失败');
      }
      return response;
    },
  });

  // 处理返回的响应数据格式(RuoYi: code=200 为成功;数据在 data/rows/顶层,统一返回整个 body)
  client.addResponseInterceptor(
    defaultResponseInterceptor({
      codeField: 'code',
      dataField: (responseData) => responseData,
      successCode: 200,
    }),
  );

  // token过期的处理(RuoYi 无刷新机制,401 直接重新认证)
  client.addResponseInterceptor(
    authenticateResponseInterceptor({
      client,
      doReAuthenticate,
      doRefreshToken: async () => {
        await doReAuthenticate();
        throw new Error('Refresh token is not supported by RuoYi backend');
      },
      enableRefreshToken: false,
      formatToken,
    }),
  );

  // 通用的错误处理(RuoYi 错误信息在 msg 字段)
  client.addResponseInterceptor(
    errorMessageResponseInterceptor((msg: string, error) => {
      const responseData = error?.response?.data ?? {};
      const errorMessage =
        responseData?.msg ?? responseData?.error ?? responseData?.message ?? '';
      message.error(errorMessage || msg);
    }),
  );

  return client;
}

export const requestClient = createRequestClient(apiURL, {
  responseReturn: 'data',
});

export const baseRequestClient = createRequestClient(apiURL, {
  responseReturn: 'data',
});
