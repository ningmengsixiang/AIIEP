import { requestClient } from '#/api/request';

export async function getData<T = any>(path: string, params?: Record<string, any>): Promise<T> {
  const res = await requestClient.get<any>(path, { params });
  return (res && res.data !== undefined ? res.data : res) as T;
}
export async function postData<T = any>(path: string, data?: any): Promise<T> {
  const res = await requestClient.post<any>(path, data === undefined ? {} : data);
  return (res && res.data !== undefined ? res.data : res) as T;
}
export async function delData(path: string): Promise<void> { await requestClient.delete(path); }
