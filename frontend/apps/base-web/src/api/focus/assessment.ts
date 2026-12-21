import type { FocusAssessTask } from '#/api/focus/config';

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

/** 评估列表行（focus_assessment） */
export interface FocusAssessment {
  assessDate?: string;
  assessorId?: number | string;
  assessorName?: string;
  assessmentNo?: string;
  assessType?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  dataSource?: string;
  frameworkVersion?: string;
  id: number | string;
  remark?: string;
  reviewComment?: string;
  reviewTime?: string;
  reviewerId?: number | string;
  reviewerName?: string;
  startTime?: string;
  status?: string;
  submitTime?: string;
  thresholdCalibrated?: string;
  thresholdVersionCode?: string;
  thresholdVersionId?: number | string;
  thresholdVersionName?: string;
  totalScore?: number | string;
  updateTime?: string;
}

/** 评估明细（focus_assessment_item） */
export interface FocusAssessmentItem {
  assessmentId?: number | string;
  createTime?: string;
  dataSource?: string;
  dimensionCode?: string;
  id?: number | string;
  itemKey?: string;
  itemName?: string;
  promptLevel?: string;
  reactionMs?: number;
  recordTime?: string;
  recorderId?: number | string;
  recorderName?: string;
  remark?: string;
  resultLevel?: string;
  rounds?: number;
  score?: number | string;
  taskCode?: string;
  taskId?: number | string;
  taskName?: string;
  taskVersion?: string;
}

/** 评估详情中的维度卡片（9 维度配置 + 已录入明细 + 维度得分） */
export interface FocusAssessmentDimension {
  description?: string;
  dimensionCode: string;
  dimensionName: string;
  items: FocusAssessmentItem[];
  score?: number | string;
  sortOrder?: number;
  tasks: FocusAssessTask[];
}

/** 评估详情 GET /focus/assessment/{id} */
export interface FocusAssessmentDetail extends FocusAssessment {
  childBirthDate?: string;
  childGender?: string;
  concerns?: string;
  dimScores?: Record<string, number | string>;
  dimensions: FocusAssessmentDimension[];
  distributionLabel?: string;
  gradeLabel?: string;
  observationNote?: string;
  strengths?: string;
  thresholdRulesJson?: string;
}

/** 发起评估入参 POST /focus/assessment/start */
export interface FocusAssessmentStartForm {
  assessDate: string;
  assessorId: number | string;
  assessType: string;
  childId: number | string;
  dataSource?: string;
  remark?: string;
}

/** 保存明细入参 POST /focus/assessment/{id}/item */
export interface FocusAssessmentItemForm {
  dataSource?: string;
  itemKey?: string;
  itemName: string;
  promptLevel?: string;
  reactionMs?: number;
  remark?: string;
  resultLevel: string;
  rounds?: number;
  taskId: number | string;
}

/** 评估分页列表 GET /focus/assessment/list */
export async function getFocusAssessmentListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusAssessment>>(
    '/focus/assessment/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        assessmentNo: formValues?.assessmentNo || undefined,
        childName: formValues?.childName || undefined,
        assessType: formValues?.assessType || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 评估详情 GET /focus/assessment/{id} */
export async function getFocusAssessmentDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusAssessmentDetail }>(
    `/focus/assessment/${id}`,
  );
  if (!res.data) {
    throw new Error('评估详情不存在');
  }
  return res.data;
}

/** 发起评估 POST /focus/assessment/start */
export async function startFocusAssessmentApi(data: FocusAssessmentStartForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/assessment/start',
    data,
  );
  return res.data;
}

/** 保存单条表现项 POST /focus/assessment/{id}/item（同 item_key 覆盖） */
export async function saveFocusAssessmentItemApi(
  id: number | string,
  data: FocusAssessmentItemForm,
) {
  const res = await requestClient.post<{ data?: FocusAssessmentItem }>(
    `/focus/assessment/${id}/item`,
    data,
  );
  return res.data;
}

/** 删除表现项 DELETE /focus/assessment/item/{itemId} */
export async function deleteFocusAssessmentItemApi(itemId: number | string) {
  return requestClient.delete(`/focus/assessment/item/${itemId}`);
}

/** 提交复核 POST /focus/assessment/{id}/submit */
export async function submitFocusAssessmentApi(id: number | string) {
  return requestClient.post(`/focus/assessment/${id}/submit`);
}

/** 复核 POST /focus/assessment/{id}/review */
export async function reviewFocusAssessmentApi(
  id: number | string,
  data: { comment?: string; pass: boolean },
) {
  return requestClient.post(`/focus/assessment/${id}/review`, data);
}

/** 作废 POST /focus/assessment/{id}/invalidate */
export async function invalidateFocusAssessmentApi(
  id: number | string,
  data: { reason: string },
) {
  return requestClient.post(`/focus/assessment/${id}/invalidate`, data);
}
