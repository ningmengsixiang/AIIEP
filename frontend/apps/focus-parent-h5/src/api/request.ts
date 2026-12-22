import axios, { type AxiosRequestConfig } from 'axios';

import { clearToken, getToken } from '#/utils/token';

const client = axios.create({
  baseURL: import.meta.env.VITE_GLOB_API_URL || '/prod-api',
  timeout: 20000,
});

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: () => void) {
  unauthorizedHandler = handler;
}

export class ApiError extends Error {
  code: number;

  constructor(message: string, code: number) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
  }
}

client.interceptors.request.use((config) => {
  const token = getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  (response) => {
    const body = response.data;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) {
        return body.data;
      }
      if (body.code === 401) {
        clearToken();
        unauthorizedHandler?.();
      }
      throw new ApiError(body.msg || '请求失败，请稍后再试', Number(body.code) || 500);
    }
    return body;
  },
  (error) => {
    const status = error?.response?.status;
    const msg = error?.response?.data?.msg || error?.message || '网络异常，请检查网络后重试';
    if (status === 401) {
      clearToken();
      unauthorizedHandler?.();
    }
    throw new ApiError(msg, status || 500);
  },
);

export function request<T>(config: AxiosRequestConfig): Promise<T> {
  return client.request(config) as unknown as Promise<T>;
}