const TOKEN_KEY = 'focus-teacher-token';
export const UNAUTHORIZED_EVENT = 'teacher-unauthorized';
export function getToken() { return localStorage.getItem(TOKEN_KEY) || ''; }
export function setToken(t: string) { localStorage.setItem(TOKEN_KEY, t); }
export function clearToken() { localStorage.removeItem(TOKEN_KEY); }

export async function teacherApi(path: string, method = 'GET', body?: any) {
  const token = getToken();
  const res = await fetch('/api/teacher' + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { 'X-Teacher-Token': token } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok || (json.code !== undefined && json.code !== 200)) {
    if (res.status === 401 || json.code === 40310) {
      clearToken();
      if (typeof window !== 'undefined') window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
    }
    const err: any = new Error(json.msg || `请求失败(${res.status})`);
    err.code = json.code; err.status = res.status; throw err;
  }
  return json.data;
}