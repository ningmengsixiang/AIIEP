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

export interface FocusDtxReview {
  aiFlag?: string;
  childId?: number | string;
  childName?: string;
  endReason?: string;
  engineType?: string;
  id: number | string;
  modelVersion?: string;
  reviewedFlag?: string;
  reviewedLabel?: string;
  reviewerName?: string;
  reviewTime?: string;
  rxNo?: string;
  safetyFlag?: string;
  safetyFlagLabel?: string;
  sceneName?: string;
  sessionId?: string;
  startedAt?: string;
  summaryText?: string;
  turnCount?: number;
  updatedAt?: string;
}

export interface FocusDtxReviewDetail extends FocusDtxReview {
  engineLabel?: string;
  notice?: string;
  npcScriptVersion?: string;
  rawDialogStored?: boolean;
  safetyFlagLabel?: string;
  sampleRate?: string;
  sceneCode?: string;
  sceneVersion?: string;
  sensitivityVersion?: string;
}

export async function getFocusDtxReviewListApi(page: PageQuery, formValues: Record<string, any>) {
  const res = await requestClient.get<PlusListResult<FocusDtxReview>>('/focus/dtx/review/list', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      safetyFlag: formValues?.safetyFlag || undefined,
      reviewedFlag: formValues?.reviewedFlag || undefined,
      keyword: formValues?.keyword || undefined,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusDtxReviewDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusDtxReviewDetail }>(`/focus/dtx/review/${id}`);
  return res.data;
}

export async function markFocusDtxReviewApi(id: number | string, data: { result: string; remark?: string }) {
  const res = await requestClient.post<{ data: Record<string, any> }>(`/focus/dtx/review/${id}/mark`, data);
  return res.data;
}
