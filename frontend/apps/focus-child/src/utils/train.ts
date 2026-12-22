import type { ChildTrainDetail } from '#/api/child';

import {
  TRAIN_ACTIVE_PREFIX,
  TRAIN_DETAIL_CACHE_PREFIX,
  TRAIN_RESULT_PREFIX,
} from '#/utils/storage';

export interface ActiveTrainSession {
  activityDesc?: string;
  childId: number | string;
  childName: string;
  deviceId: string;
  difficulty: string;
  gameType?: string;
  goalDesc?: string;
  goalId?: number | string;
  levelCode?: string;
  levelId?: number | string;
  levelName?: string;
  maxMinutes: number;
  minutes: number;
  offlineOrigin: boolean;
  planItemId: number | string;
  playDesc?: string;
  serverStarted: boolean;
  subjectName?: string;
  toolName?: string;
  sessionId: string;
  startedAt: string;
  startedAtMs: number;
  title: string;
  totalRounds: number;
}

export interface TrainResultSummary {
  abortReason?: string;
  accuracy: number;
  childName: string;
  completion: number;
  durationSec: number;
  offlineOrigin: boolean;
  planItemId: number | string;
  prompts: number;
  queued: boolean;
  rounds: number;
  sessionId: string;
  status: '1' | '2';
  title: string;
  totalRounds: number;
}

function scopedKey(prefix: string, tenantId: string, userId: string): string {
  return `${prefix}${tenantId || 'anon'}_${userId || 'anon'}`;
}

export function trainDetailCacheKey(
  tenantId: string,
  userId: string,
  planItemId: number | string,
): string {
  return `${scopedKey(TRAIN_DETAIL_CACHE_PREFIX, tenantId, userId)}_${planItemId}`;
}

export function activeTrainKey(
  tenantId: string,
  userId: string,
  planItemId?: number | string,
): string {
  const base = scopedKey(TRAIN_ACTIVE_PREFIX, tenantId, userId);
  return planItemId === undefined ? base : `${base}_${planItemId}`;
}

export function trainResultKey(
  tenantId: string,
  userId: string,
  planItemId?: number | string,
): string {
  const base = scopedKey(TRAIN_RESULT_PREFIX, tenantId, userId);
  return planItemId === undefined ? base : `${base}_${planItemId}`;
}

export function readJson<T>(key: string): null | T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return null;
    return JSON.parse(raw) as T;
  } catch {
    return null;
  }
}

export function writeJson(key: string, value: unknown): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // 存储不可用时仅保留内存状态
  }
}

export function removeKey(key: string): void {
  try {
    localStorage.removeItem(key);
  } catch {
    // ignore
  }
}

/** 本地时间格式 yyyy-MM-dd HH:mm:ss（离线场次按本地时间落库补传） */
export function formatLocalDateTime(value: Date = new Date()): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(
    value.getDate(),
  )} ${pad(value.getHours())}:${pad(value.getMinutes())}:${pad(
    value.getSeconds(),
  )}`;
}

export function readCachedTrainDetail(key: string): ChildTrainDetail | null {
  return readJson<ChildTrainDetail>(key);
}

export function readActiveTrainSession(key: string): ActiveTrainSession | null {
  const session = readJson<ActiveTrainSession>(key);
  if (!session?.sessionId || !session.startedAtMs) return null;
  return session;
}

export function readTrainResult(key: string): null | TrainResultSummary {
  const result = readJson<TrainResultSummary>(key);
  if (!result?.sessionId) return null;
  return result;
}

/** 关卡难度映射轮数：L1 6 轮 / L2 8 轮 / L3 10 轮（正向体验，不设失败） */
export function totalRoundsForDifficulty(difficulty: string): number {
  if (difficulty === '1') return 6;
  if (difficulty === '3') return 10;
  return 8;
}

export function formatDuration(totalSec: number): string {
  const safe = Math.max(0, Math.floor(totalSec));
  const minutes = Math.floor(safe / 60);
  const seconds = safe % 60;
  if (minutes <= 0) return `${seconds} 秒`;
  return `${minutes} 分 ${seconds} 秒`;
}
