import { teacherApi } from './api';
import { queueAll, queueRemove } from './offlineQueue';

let running = false;

export interface SyncResult {
  ok: number;
  failed: number;
  message: string;
}

/** 把 IndexedDB 中的离线快评逐条提交；syncKey 幂等，重复提交不会重复写入。 */
export async function syncOfflineQueue(): Promise<SyncResult> {
  if (running) return { ok: 0, failed: 0, message: '正在同步中，请稍候' };
  running = true;
  let ok = 0;
  let failed = 0;
  let lastError = '';
  try {
    const pending = await queueAll();
    for (const item of pending) {
      try {
        const { childName, queuedAt, ...payload } = item;
        await teacherApi('/quick', 'POST', payload);
        await queueRemove(item.syncKey);
        ok += 1;
      } catch (e: any) {
        failed += 1;
        lastError = e?.message || '网络异常';
      }
    }
    if (!pending.length) return { ok: 0, failed: 0, message: '' };
    if (failed) return { ok, failed, message: `已同步 ${ok} 条，剩余 ${failed} 条失败（${lastError}）` };
    return { ok, failed: 0, message: `已同步 ${ok} 条离线快评（syncKey 幂等，不重复写入）` };
  } finally {
    running = false;
  }
}