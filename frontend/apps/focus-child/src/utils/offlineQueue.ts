import type { ChildOfflineSessionPayload } from '#/api/child';

import { toRaw } from 'vue';

export interface OfflineAssessItem {
  assessmentId: string;
  reactionMs?: number;
  resultLevel: string;
  rounds: number;
  taskId: number | string;
  taskName: string;
}

/**
 * 离线训练场次（本地时间 + 稳定 sessionId；联网后按 sessionId 幂等补传）
 * origin=online 表示场次已在服务端开始，只是完成 / 中止请求断网，补传时走 finish / abort 接口。
 */
export interface OfflineTrainSession extends ChildOfflineSessionPayload {
  childName?: string;
  origin?: 'offline' | 'online';
  title?: string;
}

interface OfflineQueueBase {
  createdAt: string;
  id: string;
}

export type OfflineQueueItem =
  | (OfflineQueueBase & {
      kind: 'assessItem';
      payload: OfflineAssessItem;
    })
  | (OfflineQueueBase & {
      kind: 'trainSession';
      payload: OfflineTrainSession;
    });

const DB_NAME = 'aiep_child_offline';
const DB_VERSION = 1;
const QUEUE_STORE = 'queues';

let dbPromise: null | Promise<IDBDatabase | null> = null;

export function createQueueId(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  return `q-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

/** 为离线训练场次生成稳定 sessionId（crypto.randomUUID，降级兼容旧浏览器） */
export function createSessionId(): string {
  return createQueueId();
}

function openQueueDb(): Promise<IDBDatabase | null> {
  if (typeof indexedDB === 'undefined') return Promise.resolve(null);
  if (dbPromise) return dbPromise;
  dbPromise = new Promise<IDBDatabase | null>((resolve) => {
    try {
      const request = indexedDB.open(DB_NAME, DB_VERSION);
      request.onupgradeneeded = () => {
        const db = request.result;
        if (!db.objectStoreNames.contains(QUEUE_STORE)) {
          db.createObjectStore(QUEUE_STORE);
        }
      };
      request.addEventListener('success', () => resolve(request.result));
      request.addEventListener('error', () => resolve(null));
      request.addEventListener('blocked', () => resolve(null));
    } catch {
      resolve(null);
    }
  });
  return dbPromise;
}

/** 从 IndexedDB 读取某操作人的离线队列；不可用时返回 null（由 localStorage 兜底） */
export async function readQueueFromDb(
  storageKey: string,
): Promise<null | OfflineQueueItem[]> {
  if (!storageKey) return null;
  const db = await openQueueDb();
  if (!db) return null;
  return new Promise((resolve) => {
    try {
      const tx = db.transaction(QUEUE_STORE, 'readonly');
      const request = tx.objectStore(QUEUE_STORE).get(storageKey);
      request.addEventListener('success', () => {
        const value: unknown = request.result;
        resolve(Array.isArray(value) ? normalizeQueue(value) : null);
      });
      request.addEventListener('error', () => resolve(null));
    } catch {
      resolve(null);
    }
  });
}

/** 写入 IndexedDB（按操作人 storageKey 隔离；同时保留 localStorage 镜像） */
export async function writeQueueToDb(
  storageKey: string,
  items: OfflineQueueItem[],
): Promise<boolean> {
  if (!storageKey) return false;
  const db = await openQueueDb();
  if (!db) return false;
  return new Promise((resolve) => {
    try {
      const plain = toRaw(items).map((item) => structuredClone(toRaw(item)));
      const tx = db.transaction(QUEUE_STORE, 'readwrite');
      tx.objectStore(QUEUE_STORE).put(plain, storageKey);
      tx.addEventListener('complete', () => resolve(true));
      tx.addEventListener('error', () => resolve(false));
      tx.addEventListener('abort', () => resolve(false));
    } catch {
      resolve(false);
    }
  });
}

function normalizeQueue(parsed: unknown[]): OfflineQueueItem[] {
  return parsed.filter((item): item is OfflineQueueItem => {
    if (typeof item !== 'object' || item === null) return false;
    if (!('id' in item) || !('kind' in item) || !('payload' in item)) {
      return false;
    }
    return item.kind === 'assessItem' || item.kind === 'trainSession';
  });
}

export function readQueue(storageKey: string): OfflineQueueItem[] {
  if (!storageKey) return [];
  try {
    const raw = localStorage.getItem(storageKey);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return normalizeQueue(parsed);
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
