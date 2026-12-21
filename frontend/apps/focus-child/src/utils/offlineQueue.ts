export interface OfflineAssessItem {
  assessmentId: string;
  reactionMs?: number;
  resultLevel: string;
  rounds: number;
  taskId: number | string;
  taskName: string;
}

/**
 * 离线队列条目（T13 仅落评估表现项；T19 训练场次按同一队列结构扩展 kind=trainSession）
 */
export interface OfflineQueueItem {
  createdAt: string;
  id: string;
  kind: 'assessItem';
  payload: OfflineAssessItem;
}

export function createQueueId(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  return `q-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export function readQueue(storageKey: string): OfflineQueueItem[] {
  if (!storageKey) return [];
  try {
    const raw = localStorage.getItem(storageKey);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(
      (item): item is OfflineQueueItem =>
        typeof item === 'object' &&
        item !== null &&
        'id' in item &&
        'kind' in item &&
        'payload' in item,
    );
  } catch {
    return [];
  }
}

export function writeQueue(
  storageKey: string,
  items: OfflineQueueItem[],
): void {
  if (!storageKey) return;
  try {
    localStorage.setItem(storageKey, JSON.stringify(items));
  } catch {
    // 存储不可用时仅保留内存队列
  }
}
