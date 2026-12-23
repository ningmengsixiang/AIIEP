import { useAccessStore } from '@vben/stores';

import { requestClient } from '#/api/request';

const CLIENT_ID = 'e5cd7e4891bf95d1d19206ce24a7b32e';

interface PlusListResult<T> {
  code: number;
  msg?: string;
  rows?: T[];
  total?: number;
}

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

export interface FocusDtxRx {
  childId?: number | string;
  childName?: string;
  cycleEnd?: string;
  cycleStart?: string;
  durationLimitMin?: number;
  frequencyPerWeek?: number;
  id: number | string;
  iepPlanId?: number | string;
  iepVersion?: number | string;
  prescriberName?: string;
  rxNo?: string;
  sceneCount?: number;
  sessionCount?: number;
  status?: string;
  statusLabel?: string;
  stopReason?: string;
  updatedAt?: string;
}

export interface FocusDtxRxScene {
  accessibilityJson?: Record<string, any>;
  durationMin?: number;
  paramsJson?: Record<string, any>;
  sceneCode?: string;
  sceneId: number | string;
  sceneName?: string;
  sceneType?: string;
  sceneVersion?: string;
  scriptJson?: Record<string, any>;
  sortOrder?: number;
  targetGoalId?: number | string;
}

export interface FocusDtxRxDetail extends FocusDtxRx {
  goals?: Array<{ goalDesc?: string; id?: number | string; goalNo?: string }>;
  scenes?: FocusDtxRxScene[];
}

export interface FocusDtxSession {
  average?: number;
  avgReactionMs?: number;
  childId?: number | string;
  childName?: string;
  completionRate?: number | string;
  deviceMode?: string;
  durationLimitSnapshot?: number;
  durationSec?: number;
  endReason?: string;
  endReasonLabel?: string;
  endedAt?: string;
  id: number | string;
  initiativeCount?: number;
  interactionRounds?: number;
  rxId?: number | string;
  rxNo?: string;
  sceneCode?: string;
  sceneId?: number | string;
  sceneName?: string;
  sceneVersion?: string;
  sessionId?: string;
  startedAt?: string;
  syncStatus?: string;
  truncated?: boolean;
}

export async function getFocusDtxRxListApi(page: PageQuery, formValues: Record<string, any>) {
  const res = await requestClient.get<PlusListResult<FocusDtxRx>>('/focus/dtx/rx/list', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      keyword: formValues?.keyword || undefined,
      status: formValues?.status || undefined,
      childId: formValues?.childId || undefined,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusDtxRxDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusDtxRxDetail }>(`/focus/dtx/rx/${id}`);
  return res.data;
}

export async function createFocusDtxRxApi(data: Record<string, any>) {
  const res = await requestClient.post<{ data: FocusDtxRxDetail }>('/focus/dtx/rx', data);
  return res.data;
}

export async function updateFocusDtxRxApi(id: number | string, data: Record<string, any>) {
  const res = await requestClient.put<{ data: FocusDtxRxDetail }>(`/focus/dtx/rx/${id}`, data);
  return res.data;
}

export async function startFocusDtxRxApi(id: number | string) {
  const res = await requestClient.post<{ data: FocusDtxRxDetail }>(`/focus/dtx/rx/${id}/start`, {});
  return res.data;
}

export async function stopFocusDtxRxApi(id: number | string, reason: string) {
  const res = await requestClient.post<{ data: FocusDtxRxDetail }>(`/focus/dtx/rx/${id}/stop`, { reason });
  return res.data;
}

export async function completeFocusDtxRxApi(id: number | string) {
  const res = await requestClient.post<{ data: FocusDtxRxDetail }>(`/focus/dtx/rx/${id}/complete`, {});
  return res.data;
}

export async function createFocusDtxPairCodeApi(id: number | string) {
  const res = await requestClient.post<{ data: Record<string, any> }>(`/focus/dtx/rx/${id}/pair-code`, {});
  return res.data;
}

export async function getFocusDtxSessionListApi(page: PageQuery, formValues: Record<string, any>) {
  const res = await requestClient.get<PlusListResult<FocusDtxSession>>('/focus/dtx/session/list', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      rxId: formValues?.rxId || undefined,
      childId: formValues?.childId || undefined,
      endReason: formValues?.endReason || undefined,
      beginDate: formValues?.beginDate || undefined,
      endDate: formValues?.endDate || undefined,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusDtxSessionDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusDtxSession }>(`/focus/dtx/session/${id}`);
  return res.data;
}

export async function exportFocusDtxSessionsApi(params: Record<string, any>) {
  const accessStore = useAccessStore();
  const qs = new URLSearchParams();
  for (const key of ['rxId', 'childId', 'endReason', 'beginDate', 'endDate']) {
    const v = params?.[key];
    if (v !== undefined && v !== null && String(v).trim() !== '') qs.set(key, String(v).trim());
  }
  const base = (import.meta.env.VITE_GLOB_API_URL as string) || '/api';
  const res = await fetch(`${base}/focus/dtx/session/export?${qs.toString()}`, {
    headers: {
      Authorization: `Bearer ${accessStore.accessToken || ''}`,
      clientid: CLIENT_ID,
    },
  });
  const ct = res.headers.get('content-type') || '';
  if (!res.ok || (ct.includes('application/json') && !ct.includes('text/csv'))) {
    let msg = '导出失败';
    try {
      const j = await res.json();
      msg = j?.msg || msg;
    } catch {
      /* ignore */
    }
    throw new Error(msg);
  }
  return await res.blob();
}
