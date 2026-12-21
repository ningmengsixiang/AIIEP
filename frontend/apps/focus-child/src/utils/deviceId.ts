import { createQueueId } from '#/utils/offlineQueue';

const DEVICE_ID_KEY = 'aiep_child_device_id';

/** 设备标识：首次生成后存 localStorage（用于离线队列与后续场次来源识别） */
export function getDeviceId(): string {
  try {
    const existing = localStorage.getItem(DEVICE_ID_KEY);
    if (existing) return existing;
    const created = `PAD-${createQueueId().slice(0, 8).toUpperCase()}`;
    localStorage.setItem(DEVICE_ID_KEY, created);
    return created;
  } catch {
    return 'PAD-LOCAL';
  }
}
