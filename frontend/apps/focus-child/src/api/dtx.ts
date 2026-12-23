const BASE = (import.meta.env.VITE_GLOB_API_URL ?? '/api').replace(/\/$/, '');

export interface DtxDialogTemplate {
  emotionBranches?: Record<string, string>;
  intent?: string;
  reply?: string;
  safetyFallback?: string;
}

export interface DtxScene {
  accessibilityJson?: Record<string, any>;
  durationMin?: number;
  paramsJson?: Record<string, any>;
  sceneCode: string;
  sceneId: string | number;
  sceneName: string;
  sceneType?: string;
  sceneVersion?: string;
  scriptJson?: { dialogs?: DtxDialogTemplate[]; nodes?: any[] };
  sortOrder?: number;
}

export interface DtxContext {
  childId?: string | number;
  childName?: string;
  durationLimitMin?: number;
  expiresIn?: number;
  rxId?: string | number;
  rxNo?: string;
  scenes: DtxScene[];
  status?: string;
  token?: string;
}

export interface DtxDialogResult {
  aiFlag?: string;
  aiNotice?: string;
  engineConfigured?: string;
  engineType?: string;
  fallback?: boolean;
  intent?: string;
  matchedKeyword?: string;
  modelVersion?: string;
  reply: string;
  safetyAction?: string;
  safetyCategory?: string;
  safetyCategoryLabel?: string;
  safetyFlag?: string;
  safetyHit?: boolean;
  sessionId?: string;
  templateId?: string;
  turnCount?: number;
}

async function call<T>(path: string, options: { body?: unknown; method?: string; token?: string; skipChildToken?: boolean } = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json', 'Accept-Language': 'zh-CN' };
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  if (options.token && !options.skipChildToken) headers['X-Child-Token'] = options.token;
  let res: Response;
  try {
    res = await fetch(`${BASE}${path}`, {
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      headers,
      method: options.method ?? 'GET',
    });
  } catch {
    throw new Error('现在没有网络，请联网后再试一次');
  }
  let json: any = null;
  try {
    json = await res.json();
  } catch {
    /* ignore */
  }
  if (!res.ok || !json || (json.code !== undefined && json.code !== 200)) {
    const err: any = new Error(json?.msg || (res.status === 401 ? '配对已过期，请让老师重新生成配对码' : '请求失败，请稍后再试'));
    err.status = res.status;
    err.code = json?.code ?? res.status;
    throw err;
  }
  return json.data as T;
}

export function pairDtx(pairCode: string) {
  return call<DtxContext>('/focus/child-api/dtx/pair', { body: { pairCode }, method: 'POST', skipChildToken: true });
}

export function getDtxContext(token: string) {
  return call<DtxContext>('/focus/child-api/dtx/context', { token });
}

export function startDtx(token: string, body: Record<string, unknown>) {
  return call<Record<string, any>>('/focus/child-api/dtx/sessions/start', { body, method: 'POST', token });
}

export function dialogDtx(token: string, sessionId: string, body: Record<string, unknown>) {
  return call<DtxDialogResult>(`/focus/child-api/dtx/sessions/${encodeURIComponent(sessionId)}/dialog`, { body, method: 'POST', token });
}

export function finishDtx(token: string, sessionId: string, body: Record<string, unknown>) {
  return call<Record<string, any>>(`/focus/child-api/dtx/sessions/${encodeURIComponent(sessionId)}/finish`, { body, method: 'POST', token });
}

export function abortDtx(token: string, sessionId: string, body: Record<string, unknown>) {
  return call<Record<string, any>>(`/focus/child-api/dtx/sessions/${encodeURIComponent(sessionId)}/abort`, { body, method: 'POST', token });
}

export function safetyDtx(token: string, sessionId: string, keyword: string) {
  return call<Record<string, any>>(`/focus/child-api/dtx/sessions/${encodeURIComponent(sessionId)}/safety`, { body: { keyword }, method: 'POST', token });
}
