import { requestClient } from '#/api/request';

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

export interface FocusDtxScene {
  accessibilityJson?: Record<string, boolean>;
  accessibilityReady?: boolean;
  ageRange?: string;
  assetsLicenseJson?: Record<string, any>;
  canApprove?: boolean;
  canEdit?: boolean;
  canNewVersion?: boolean;
  canOffline?: boolean;
  canSubmit?: boolean;
  carrier?: string;
  carrierLabel?: string;
  completionRule?: string;
  createdAt?: string;
  createdBy?: number | string;
  difficultyJson?: Record<string, any>;
  durationMin?: number;
  id: number | string;
  isSimulated?: string;
  name?: string;
  reviewNote?: string;
  reviewRecord?: Record<string, any>;
  sceneCode?: string;
  sceneType?: string;
  sceneTypeLabel?: string;
  scriptJson?: Record<string, any>;
  sensitivityVersion?: string;
  status?: string;
  statusLabel?: string;
  targetSkillsJson?: string[];
  updatedAt?: string;
  versionNo?: string;
}

export async function getFocusDtxSceneListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusDtxScene>>(
    '/focus/dtx/scene/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        keyword: formValues?.keyword || undefined,
        status: formValues?.status || undefined,
        sceneType: formValues?.sceneType || undefined,
        carrier: formValues?.carrier || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusDtxSceneDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}`);
  return res.data;
}
export async function createFocusDtxSceneApi(data: Record<string, any>) {
  const res = await requestClient.post<{ data: FocusDtxScene }>('/focus/dtx/scene', data);
  return res.data;
}
export async function updateFocusDtxSceneApi(id: number | string, data: Record<string, any>) {
  const res = await requestClient.put<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}`, data);
  return res.data;
}
export async function submitFocusDtxSceneApi(id: number | string) {
  const res = await requestClient.post<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}/submit`, {});
  return res.data;
}
export async function approveFocusDtxSceneApi(id: number | string, note?: string) {
  const res = await requestClient.post<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}/approve`, { note });
  return res.data;
}
export async function offlineFocusDtxSceneApi(id: number | string, reason?: string) {
  const res = await requestClient.post<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}/offline`, { reason });
  return res.data;
}
export async function newVersionFocusDtxSceneApi(id: number | string) {
  const res = await requestClient.post<{ data: FocusDtxScene }>(`/focus/dtx/scene/${id}/new-version`, {});
  return res.data;
}
