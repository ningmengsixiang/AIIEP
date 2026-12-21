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

/** 阶段评量列表查询 */
export interface FocusStageReviewQuery {
  childId?: number | string;
  childName?: string;
  planId?: number | string;
  planVersion?: number | string;
  reviewNo?: string;
  status?: string;
}

/** 阶段评量列表/详情行 */
export interface FocusStageReview {
  auditComment?: string;
  auditTime?: string;
  auditorId?: number | string;
  auditorName?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  comment?: string;
  createTime?: string;
  id: number | string;
  itemCount?: number;
  overallRate?: number | string;
  planId?: number | string;
  planNo?: string;
  planVersion?: number;
  ratedCount?: number;
  remark?: string;
  reviewDate?: string;
  reviewerId?: number | string;
  reviewerName?: string;
  reviewNo?: string;
  status?: string;
  updateTime?: string;
}

/** 评量项快照与评分 */
export interface FocusStageReviewItem {
  achieveLevel?: null | string;
  basis?: null | string;
  dataSnapshot?: null | Record<string, unknown>;
  goalDesc?: string;
  goalId: number | string;
  goalNo?: string;
  id?: number | string;
  reviewId?: number | string;
  sortOrder?: number;
  suggestion?: null | string;
}

/** 评量详情（含评量项） */
export interface FocusStageReviewDetail extends FocusStageReview {
  items: FocusStageReviewItem[];
}

/** 评量项评分表单 */
export interface FocusStageReviewRateForm {
  achieveLevel: string;
  basis: string;
  goalId: number | string;
  suggestion?: string;
}

/** 发起评量表 POST /focus/stage-review/create */
export async function createFocusStageReviewApi(data: {
  planId: number | string;
}) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/stage-review/create',
    data,
  );
  return res.data;
}

/** 评量列表 GET /focus/stage-review/list */
export async function getFocusStageReviewListApi(
  page: PageQuery,
  formValues: FocusStageReviewQuery,
) {
  const res = await requestClient.get<PlusListResult<FocusStageReview>>(
    '/focus/stage-review/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        reviewNo: formValues?.reviewNo || undefined,
        planId: formValues?.planId || undefined,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        status: formValues?.status || undefined,
        planVersion: formValues?.planVersion || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 评量详情 GET /focus/stage-review/{id} */
export async function getFocusStageReviewDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusStageReviewDetail }>(
    `/focus/stage-review/${id}`,
  );
  if (!res.data) {
    throw new Error('阶段评量表不存在');
  }
  return res.data;
}

/** 保存单项评分 PUT /focus/stage-review/{id}/item */
export async function rateFocusStageReviewItemApi(
  id: number | string,
  data: FocusStageReviewRateForm,
) {
  return requestClient.put(`/focus/stage-review/${id}/item`, data);
}

/** 提交复核 POST /focus/stage-review/{id}/submit */
export async function submitFocusStageReviewApi(
  id: number | string,
  data?: { comment?: string },
) {
  return requestClient.post(`/focus/stage-review/${id}/submit`, data ?? {});
}

/** 复核 POST /focus/stage-review/{id}/audit */
export async function auditFocusStageReviewApi(
  id: number | string,
  data: { comment?: string; pass: boolean },
) {
  return requestClient.post(`/focus/stage-review/${id}/audit`, data);
}

/** 作废 POST /focus/stage-review/{id}/invalidate */
export async function invalidateFocusStageReviewApi(
  id: number | string,
  data?: { reason?: string },
) {
  return requestClient.post(`/focus/stage-review/${id}/invalidate`, data ?? {});
}

/** 一键带入修订 POST /focus/stage-review/{id}/revise，返回新版计划草稿 id */
export async function reviseFocusStageReviewApi(
  id: number | string,
  data?: { reason?: string },
) {
  const res = await requestClient.post<{ data?: number | string }>(
    `/focus/stage-review/${id}/revise`,
    data ?? {},
  );
  return res.data;
}
