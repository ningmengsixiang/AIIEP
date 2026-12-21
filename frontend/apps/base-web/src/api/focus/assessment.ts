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

/** 评估报告维度得分（雷达 / 得分表，F3.7） */
export interface FocusAssessmentReportDimension {
  description?: string;
  dimensionCode: string;
  dimensionName: string;
  failedCount?: number;
  independentCount?: number;
  itemCount?: number;
  maxScore?: null | number | string;
  notEvaluatedCount?: number;
  promptedCount?: number;
  ratio?: null | number | string;
  score?: null | number | string;
  sortOrder?: number;
  evaluated?: boolean;
}

/** 评估报告专业观察记录 */
export interface FocusAssessmentObservation {
  dataSource?: string;
  dataSourceLabel?: string;
  dimensionCode?: string;
  dimensionName?: string;
  itemKey?: string;
  itemName?: string;
  recordTime?: string;
  recorderName?: string;
  remark?: string;
  resultLevel?: string;
}

/** 评估报告数据 GET /focus/assessment/{id}/report */
export interface FocusAssessmentReport {
  assessDate?: string;
  assessType?: string;
  assessmentId: number | string;
  assessmentNo?: string;
  assessorName?: string;
  childBirthDate?: string;
  childGender?: string;
  childId?: number | string;
  childNameMask?: string;
  childNo?: string;
  concerns?: string;
  dataSource?: string;
  dataSourceLabel?: string;
  dataSourceLegend?: string[];
  dimensions: FocusAssessmentReportDimension[];
  disclaimer?: string;
  distributionLabel?: string;
  frameworkVersion?: string;
  generatedAt?: string;
  gradeLabel?: string;
  observationNote?: string;
  observations?: FocusAssessmentObservation[];
  reviewComment?: string;
  reviewerName?: string;
  reviewTime?: string;
  status?: string;
  strengths?: string;
  submitTime?: string;
  thresholdCalibrated?: string;
  thresholdVersionCode?: string;
  thresholdVersionId?: number | string;
  thresholdVersionName?: string;
  totalScore?: null | number | string;
}

/** 复评对比单侧评估摘要 */
export interface FocusAssessmentCompareSide {
  assessDate?: string;
  assessType?: string;
  assessmentNo?: string;
  assessorId?: number | string;
  assessorName?: string;
  dataSource?: string;
  dataSourceLabel?: string;
  distributionLabel?: string;
  frameworkVersion?: string;
  gradeLabel?: string;
  id: number | string;
  reviewerId?: number | string;
  reviewerName?: string;
  reviewTime?: string;
  thresholdCalibrated?: string;
  thresholdVersionCode?: string;
  thresholdVersionId?: number | string;
  thresholdVersionName?: string;
  totalScore?: null | number | string;
}

/** 复评对比维度差值行 */
export interface FocusAssessmentCompareDimension {
  baseEvaluated?: boolean;
  baseScore?: null | number | string;
  baseText?: string;
  delta?: null | number | string;
  deltaText?: string;
  dimensionCode: string;
  dimensionName: string;
  maxScore?: null | number | string;
  sortOrder?: number;
  targetEvaluated?: boolean;
  targetScore?: null | number | string;
  targetText?: string;
  trend?: string;
}

/** 复评对比汇总 */
export interface FocusAssessmentCompareSummary {
  baseTotalScore?: null | number | string;
  declinedCount?: number;
  dimensionCount?: number;
  flatCount?: number;
  improvedCount?: number;
  notEvaluatedCount?: number;
  targetTotalScore?: null | number | string;
  totalDelta?: null | number | string;
  totalTrend?: string;
}

/** 复评对比 GET /focus/assessment/compare */
export interface FocusAssessmentCompare {
  base: FocusAssessmentCompareSide;
  childId?: number | string;
  childNameMask?: string;
  childNo?: string;
  dimensions: FocusAssessmentCompareDimension[];
  disclaimer?: string;
  frameworkVersion?: string;
  generatedAt?: string;
  summary?: FocusAssessmentCompareSummary;
  target: FocusAssessmentCompareSide;
}

/** 评估报告导出结果 GET /focus/assessment/{id}/report/export */
export interface FocusAssessmentExport {
  expireSeconds?: number;
  exportedAt?: string;
  fileName?: string;
  ossId?: number | string;
  url?: string;
  watermark?: string;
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
        childId: formValues?.childId || undefined,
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

/** 评估报告数据 GET /focus/assessment/{id}/report */
export async function getFocusAssessmentReportApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusAssessmentReport }>(
    `/focus/assessment/${id}/report`,
  );
  if (!res.data) {
    throw new Error('评估报告不存在');
  }
  return res.data;
}

/** 复评对比 GET /focus/assessment/compare */
export async function compareFocusAssessmentApi(params: {
  baseId: number | string;
  targetId: number | string;
}) {
  const res = await requestClient.get<{ data?: FocusAssessmentCompare }>(
    '/focus/assessment/compare',
    { params },
  );
  if (!res.data) {
    throw new Error('复评对比数据为空');
  }
  return res.data;
}

/** 导出评估报告 GET /focus/assessment/{id}/report/export */
export async function exportFocusAssessmentReportApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusAssessmentExport }>(
    `/focus/assessment/${id}/report/export`,
  );
  if (!res.data) {
    throw new Error('评估报告导出失败');
  }
  return res.data;
}
