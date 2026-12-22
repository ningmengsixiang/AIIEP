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

/** 报告快照（F8.1 / T21） */
export interface FocusReportSnapshot {
  assessments?: {
    assessDate?: string;
    assessmentNo?: string;
    assessType?: string;
    id: number | string;
    role?: string;
    totalScore?: number | string;
  }[];
  child?: {
    birthDate?: string;
    childNo?: string;
    gender?: string;
    id?: number | string;
    name?: string;
  };
  dataSourceLegend?: string[];
  dimensions?: {
    baseRatio?: number | string;
    baseScore?: number | string;
    currentRatio?: number | string;
    currentScore?: number | string;
    delta?: number | string;
    dimensionCode?: string;
    dimensionName?: string;
  }[];
  disclaimer?: string;
  generatedAt?: string;
  goalAchievement?: {
    achieveLabel?: string;
    achieveLevel?: null | string;
    baselineValue?: string;
    basis?: string;
    dimensionCode?: string;
    dimensionName?: string;
    goalDesc?: string;
    goalId?: number | string;
    goalNo?: string;
    goalType?: string;
    suggestion?: string;
    targetValue?: string;
  }[];
  observations?: {
    count?: number;
    items?: {
      content?: string;
      dataSource?: string;
      id?: number | string;
      obsTime?: string;
      scene?: string;
      tags?: string[];
    }[];
  };
  period?: { end?: string; start?: string };
  plan?: {
    cycleEnd?: string;
    cycleStart?: string;
    id?: number | string;
    planNo?: string;
    planType?: string;
    versionNo?: number;
  };
  radar?: {
    base?: Record<string, number | string>;
    current?: Record<string, number | string>;
  };
  review?: {
    comment?: string;
    id?: number | string;
    itemCount?: number;
    overallRate?: number | string;
    reviewDate?: string;
    reviewNo?: string;
  };
  signature?: {
    signedAt?: string;
    signedBy?: string;
    signedById?: number | string;
  };
  suggestions?: string;
  training?: {
    attendanceRate?: number | string;
    checkedCount?: number;
    scheduleCount?: number;
    sessions?: number;
    totalDurationSec?: number;
    totalMinutes?: number;
  };
  trend?: string;
  trendDetail?: {
    baseAvgRatio?: number | string;
    currentAvgRatio?: number | string;
    delta?: number | string;
    threshold?: number | string;
  };
}

/** 阶段报告行 / 详情 */
export interface FocusReport {
  aiFlag?: string;
  assessmentIds?: string;
  baseAvgRatio?: number | string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  currentAvgRatio?: number | string;
  exportCount?: number;
  id: number | string;
  invalidReason?: string;
  originReportId?: number | string;
  originReportNo?: string;
  periodEnd?: string;
  periodStart?: string;
  planId?: number | string;
  planNo?: string;
  planVersion?: number;
  remark?: string;
  reportNo?: string;
  reportType?: string;
  reviewId?: number | string;
  reviewNo?: string;
  signedAt?: string;
  signedBy?: number | string;
  signedByName?: string;
  snapshot?: FocusReportSnapshot;
  status?: string;
  suggestions?: string;
  trend?: string;
  updateTime?: string;
}

/** 报告生成入参 */
export interface FocusReportGenerateForm {
  childId: number | string;
  originReportId?: number | string;
  periodEnd: string;
  periodStart: string;
  planId: number | string;
  reportType?: string;
  reviewId: number | string;
}

/** 报告分页列表 */
export async function getFocusReportListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusReport>>(
    '/focus/report/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        status: formValues?.status || undefined,
        reportType: formValues?.reportType || undefined,
        keyword: formValues?.keyword || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 报告详情 */
export async function getFocusReportDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusReport }>(
    `/focus/report/${id}`,
  );
  if (!res.data) {
    throw new Error('报告不存在');
  }
  return res.data;
}

/** 生成报告草稿 */
export async function generateFocusReportApi(data: FocusReportGenerateForm) {
  const res = await requestClient.post<{ data?: FocusReport }>(
    '/focus/report/generate',
    data,
  );
  return res.data;
}

/** 修改报告建议（仅草稿） */
export async function updateFocusReportDraftApi(data: {
  id: number | string;
  remark?: string;
  suggestions: string;
}) {
  const res = await requestClient.put<{ data?: FocusReport }>(
    '/focus/report/draft',
    data,
  );
  return res.data;
}

/** 提交审核 */
export async function submitFocusReportApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusReport }>(
    `/focus/report/${id}/submit`,
  );
  return res.data;
}

/** 签发报告 */
export async function signFocusReportApi(
  id: number | string,
  signedBy?: number | string,
) {
  const res = await requestClient.post<{ data?: FocusReport }>(
    `/focus/report/${id}/sign`,
    signedBy === undefined ? {} : { signedBy },
  );
  return res.data;
}

/** 作废报告（原因必填） */
export async function invalidateFocusReportApi(
  id: number | string,
  reason: string,
) {
  const res = await requestClient.post<{ data?: FocusReport }>(
    `/focus/report/${id}/invalidate`,
    { reason },
  );
  return res.data;
}

/** 报告导出结果（标准版 / 家长版） */
export interface FocusReportExportResult {
  expireSeconds?: number;
  exportCount?: number;
  exportedAt?: string;
  fileName?: string;
  mode?: string;
  modeLabel?: string;
  ossId?: number | string;
  url?: string;
  watermark?: string;
}

/** 历史报告趋势点 */
export interface FocusReportTrendPoint {
  baseAvgRatio?: number | string;
  baseRatios?: Record<string, number | string>;
  currentAvgRatio?: number | string;
  currentRatios?: Record<string, number | string>;
  delta?: number | string;
  periodEnd?: string;
  periodStart?: string;
  reportId?: number | string;
  reportNo?: string;
  reportType?: string;
  signedAt?: string;
  signedByName?: string;
  status?: string;
  trend?: string;
}

/** 历史报告趋势 */
export interface FocusReportTrendMissing {
  hint?: string;
  planId?: number | string;
  planNo?: string;
  planVersion?: number;
  reviewDate?: string;
  reviewId?: number | string;
  reviewNo?: string;
  status?: string;
  statusLabel?: string;
}

export interface FocusReportTrend {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  dimensionCodes?: string[];
  dimensionNames?: Record<string, string>;
  missingReports?: FocusReportTrendMissing[];
  points?: FocusReportTrendPoint[];
  reportCount?: number;
}

/** 导出报告 PDF（mode: standard 标准版 / parent 家长版） */
export async function exportFocusReportApi(
  id: number | string,
  mode: 'parent' | 'standard' = 'standard',
) {
  const res = await requestClient.get<{ data?: FocusReportExportResult }>(
    `/focus/report/${id}/export`,
    { params: { mode } },
  );
  if (!res.data) {
    throw new Error('导出失败：未返回下载信息');
  }
  return res.data;
}

/** 查询儿童历史报告趋势（仅已签发报告，按周期升序） */
export async function getFocusReportTrendApi(childId: number | string) {
  const res = await requestClient.get<{ data?: FocusReportTrend }>(
    '/focus/report/trend',
    { params: { childId } },
  );
  return (
    res.data ?? {
      dimensionCodes: [],
      dimensionNames: {},
      points: [],
      reportCount: 0,
    }
  );
}
