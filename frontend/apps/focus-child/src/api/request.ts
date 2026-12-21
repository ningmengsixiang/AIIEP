import { getStoredToken, setStoredToken } from '#/utils/storage';

/** PC 端默认客户端（sys_client 内置），登录与后续请求保持一致 */
export const CLIENT_ID = 'e5cd7e4891bf95d1d19206ce24a7b32e';

const BASE_URL = (import.meta.env.VITE_GLOB_API_URL ?? '/api').replace(
  /\/$/,
  '',
);
const REQUEST_TIMEOUT_MS = 15_000;

export class ApiError extends Error {
  readonly code: number;
  readonly isNetwork: boolean;

  constructor(message: string, code: number, isNetwork = false) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
    this.isNetwork = isNetwork;
  }
}

export interface RequestOptions {
  body?: unknown;
  headers?: Record<string, string>;
  method?: 'DELETE' | 'GET' | 'POST' | 'PUT';
  skipAuth?: boolean;
}

interface ApiEnvelope<T> {
  code?: number;
  data?: T;
  msg?: string;
}

let unauthorizedHandler: (() => void) | null = null;

/** 401 统一回调由 main.ts 注入，避免 request 与 store/router 循环依赖 */
export function setUnauthorizedHandler(handler: () => void): void {
  unauthorizedHandler = handler;
}

function handleUnauthorized(message: string): never {
  setStoredToken('');
  if (unauthorizedHandler) {
    unauthorizedHandler();
  }
  throw new ApiError(message || '登录状态已失效，请重新登录', 401);
}

export async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const {
    body,
    headers: extraHeaders,
    method = 'GET',
    skipAuth = false,
  } = options;
  if (typeof navigator !== 'undefined' && navigator.onLine === false) {
    throw new ApiError('现在没有网络，联网后再试一次', 0, true);
  }
  const headers = new Headers(extraHeaders);
  headers.set('Accept', 'application/json');
  headers.set('Accept-Language', 'zh-CN');
  headers.set('clientid', CLIENT_ID);
  if (body !== undefined) {
    headers.set('Content-Type', 'application/json');
  }
  if (!skipAuth) {
    const token = getStoredToken();
    if (token) {
      headers.set('Authorization', `Bearer ${token}`);
    }
  }
  const controller = new AbortController();
  const timer = globalThis.setTimeout(
    () => controller.abort(),
    REQUEST_TIMEOUT_MS,
  );
  let response: Response;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      body: body === undefined ? undefined : JSON.stringify(body),
      headers,
      method,
      signal: controller.signal,
    });
  } catch {
    throw new ApiError('网络有点慢，请稍后再试一次', 0, true);
  } finally {
    globalThis.clearTimeout(timer);
  }

  let envelope: ApiEnvelope<T>;
  try {
    envelope = (await response.json()) as ApiEnvelope<T>;
  } catch {
    if (response.status === 401) {
      handleUnauthorized('登录状态已失效，请重新登录');
    }
    throw new ApiError('服务暂时忙不过来，请稍后再试', response.status);
  }
  if (envelope.code === 401) {
    if (skipAuth) {
      throw new ApiError(envelope.msg || '账号或密码没有对上，请再试一次', 401);
    }
    handleUnauthorized(envelope.msg || '登录状态已失效，请重新登录');
  }
  if (envelope.code !== 200) {
    throw new ApiError(
      envelope.msg || '这一步还没有完成，请稍后再试一次',
      envelope.code ?? response.status,
    );
  }
  return envelope.data as T;
}
