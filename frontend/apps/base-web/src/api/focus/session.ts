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

/** 训练场次（focus_training_session，T18 / T20） */
export interface FocusSession {
  abortReason?: string;
  activityDesc?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  corrections?: FocusSessionCorrection[];
  createTime?: string;
  dataSource?: string;
  deviceId?: string;
  durationExceeded?: string;
  durationSec?: number;
  endTime?: string;
  goalDesc?: string;
  goalId?: number | string;
  id: number | string;
  levelCode?: string;
  levelId?: number | string;
  levelName?: string;
  metrics?: Record<string, any>;
  offlineFlag?: string;
  operatorId?: number | string;
  operatorName?: string;
  planId?: number | string;
  planItemId?: number | string;
  planItemNo?: string;
  planNo?: string;
  remark?: string;
  sessionId?: string;
  source?: string;
  startTime?: string;
  status?: string;
  updateTime?: string;
}

/** 更正申请留痕 */
export interface FocusSessionCorrection {
  auditId?: number | string;
  correctedMetrics?: Record<string, any>;
  opTime?: string;
  operatorId?: number | string;
  operatorName?: string;
  originalMetrics?: Record<string, any>;
  reason?: string;
}

/** 更正申请入参 */
export interface FocusSessionCorrectForm {
  correctedMetrics: Record<string, any>;
  reason: string;
}

/** 维度时长占比 */
export interface FocusSessionDimensionShare {
  dimensionCode?: string;
  dimensionName?: string;
  durationMinutes?: number;
  durationSec?: number;
  ratio?: number | string;
  sessionCount?: number;
}

/** 训练汇总（GET /focus/session/summary） */
export interface FocusSessionSummary {
  attendedCount?: number;
  attendanceRate?: number | string;
  checkedCount?: number;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  dimensionShares?: FocusSessionDimensionShare[];
  from?: string;
  scheduleCount?: number;
  sessionCount?: number;
  to?: string;
  totalDurationSec?: number;
  totalMinutes?: number;
}

/** 目标进度（周 / 月聚合） */
export interface FocusTrainingGoalProgress {
  baselineValue?: string;
  dimensionCode?: string;
  dimensionName?: string;
  endDate?: string;
  goalDesc?: string;
  goalId?: number | string;
  goalNo?: string;
  goalStatus?: string;
  lastSessionTime?: string;
  latestAchieveLevel?: string;
  latestReviewDate?: string;
  measureFreq?: string;
  measureMethod?: string;
  sessionCount?: number;
  startDate?: string;
  targetValue?: string;
  totalDurationSec?: number;
  totalMinutes?: number;
}

/** 训练周 / 月聚合（GET /focus/session/period-summary，F7.3 / T20） */
export interface FocusTrainingPeriodSummary extends FocusSessionSummary {
  anchorDate?: string;
  goalProgress?: FocusTrainingGoalProgress[];
  periodType?: string;
}

/** 训练记录分页列表 */
export async function getFocusSessionListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const [from, to] = formValues?.dateRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusSession>>(
    '/focus/session/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        status: formValues?.status || undefined,
        source: formValues?.source || undefined,
        offlineFlag: formValues?.offlineFlag || undefined,
        keyword: formValues?.keyword || undefined,
        from: from || undefined,
        to: to || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 场次详情（含更正申请留痕） */
export async function getFocusSessionDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusSession }>(
    `/focus/session/${id}`,
  );
  return res.data;
}

/** 提交更正申请（只留痕，不覆盖原场次指标） */
export async function correctFocusSessionApi(
  id: number | string,
  data: FocusSessionCorrectForm,
) {
  const res = await requestClient.post<{ data?: FocusSession }>(
    `/focus/session/${id}/correct`,
    data,
  );
  return res.data;
}

/** 训练汇总（次数、时长、出勤率、维度占比） */
export async function getFocusSessionSummaryApi(
  childId: number | string,
  from?: string,
  to?: string,
) {
  const res = await requestClient.get<{ data?: FocusSessionSummary }>(
    '/focus/session/summary',
    { params: { childId, from: from || undefined, to: to || undefined } },
  );
  return res.data;
}

/** 训练周 / 月聚合（周一至周日 / 自然月，含目标进度） */
export async function getFocusTrainingPeriodSummaryApi(
  childId: number | string,
  periodType: 'month' | 'week',
  anchor?: string,
) {
  const res = await requestClient.get<{ data?: FocusTrainingPeriodSummary }>(
    '/focus/session/period-summary',
    { params: { anchor: anchor || undefined, childId, periodType } },
  );
  return res.data;
}
