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

/** 居家干预指导内容（focus_guidance_content，T33） */
export interface FocusGuidanceContent {
  ageMax?: number;
  ageMin?: number;
  ageRange?: string;
  aiFlag?: string;
  authorId?: number | string;
  authorName?: string;
  body?: string;
  canApprove?: boolean;
  canEdit?: boolean;
  canOffline?: boolean;
  canSubmit?: boolean;
  contentNo?: string;
  contentType?: string;
  contentTypeLabel?: string;
  createTime?: string;
  dimension?: string;
  dimensionLabel?: string;
  id: number | string;
  isAiGenerated?: string;
  mediaIds?: string[];
  mediaUrls?: string[];
  reviewerId?: number | string;
  reviewerName?: string;
  sceneTags?: string[];
  status?: string;
  statusLabel?: string;
  title?: string;
  updateTime?: string;
  viewCount?: number;
}

export interface FocusGuidanceForm {
  ageMax?: number;
  ageMin?: number;
  body: string;
  contentType: string;
  dimension: string;
  isAiGenerated?: string;
  mediaIds: string[];
  sceneTags: string[];
  title: string;
}

/** 家庭观察记录（focus_family_observation，T33） */
export interface FocusFamilyObservation {
  behaviorLabels?: string[];
  behaviorTags?: string[];
  canReview?: boolean;
  childId?: number | string;
  childNameMask?: string;
  childNo?: string;
  contextDesc?: string;
  createTime?: string;
  dataSource?: string;
  freqOrDuration?: string;
  guardianId?: number | string;
  guardianNameMask?: string;
  id: number | string;
  mirrorObservationId?: number | string;
  photoFileIds?: string[];
  photoUrls?: string[];
  reviewComment?: string;
  reviewerId?: number | string;
  reviewerName?: string;
  scene?: string;
  sceneLabel?: string;
  status?: string;
  statusLabel?: string;
  updateTime?: string;
}

export async function getFocusGuidanceListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusGuidanceContent>>(
    '/focus/family/library/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        keyword: formValues?.keyword || undefined,
        dimension: formValues?.dimension || undefined,
        status: formValues?.status || undefined,
        scene: formValues?.scene || undefined,
        age: formValues?.age ?? undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusGuidanceDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusGuidanceContent }>(
    `/focus/family/library/${id}`,
  );
  if (!res.data) {
    throw new Error('指导内容不存在');
  }
  return res.data;
}

export async function createFocusGuidanceApi(data: FocusGuidanceForm) {
  const res = await requestClient.post<{ data?: FocusGuidanceContent }>(
    '/focus/family/library',
    data,
  );
  return res.data;
}

export async function updateFocusGuidanceApi(
  id: number | string,
  data: FocusGuidanceForm,
) {
  const res = await requestClient.put<{ data?: FocusGuidanceContent }>(
    `/focus/family/library/${id}`,
    data,
  );
  return res.data;
}

export async function submitFocusGuidanceApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusGuidanceContent }>(
    `/focus/family/library/${id}/submit`,
  );
  return res.data;
}

export async function approveFocusGuidanceApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusGuidanceContent }>(
    `/focus/family/library/${id}/approve`,
  );
  return res.data;
}

export async function offlineFocusGuidanceApi(
  id: number | string,
  data: { reason: string },
) {
  const res = await requestClient.post<{ data?: FocusGuidanceContent }>(
    `/focus/family/library/${id}/offline`,
    data,
  );
  return res.data;
}

export async function uploadGuidanceMediaApi(file: File, kind?: string) {
  const res = await requestClient.upload<{
    code?: number;
    data?: { fileId: string; mediaType: string; size: number; url: string };
    msg?: string;
  }>('/focus/family/library/media/upload', {
    file,
    kind: kind || undefined,
  });
  if (!res?.data?.fileId) {
    throw new Error(res?.msg || '上传失败');
  }
  return res.data;
}

export function guidanceMediaUrl(fileId?: string) {
  return fileId ? `/api/media/${fileId}` : '';
}

export async function getFamilyObservationListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusFamilyObservation>>(
    '/focus/family/observation/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        status: formValues?.status || undefined,
        scene: formValues?.scene || undefined,
        keyword: formValues?.keyword || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFamilyObservationDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusFamilyObservation }>(
    `/focus/family/observation/${id}`,
  );
  if (!res.data) {
    throw new Error('家庭观察记录不存在');
  }
  return res.data;
}

export async function reviewFamilyObservationApi(
  id: number | string,
  data: { pass: boolean; comment: string },
) {
  const res = await requestClient.post<{ data?: FocusFamilyObservation }>(
    `/focus/family/observation/${id}/review`,
    data,
  );
  return res.data;
}
