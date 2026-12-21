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

/** 计划列表行（focus_iep_plan） */
export interface FocusPlan {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  closeSummary?: string;
  closeTime?: string;
  createTime?: string;
  cycleEnd?: string;
  cycleStart?: string;
  effectiveAt?: string;
  goalCount?: number;
  id: number | string;
  isCurrent?: string;
  longGoalCount?: number;
  nextReviewDate?: string;
  parentPlanId?: number | string;
  planNo?: string;
  planType?: string;
  rejectReason?: string;
  remark?: string;
  reviseReason?: string;
  serviceCount?: number;
  shortGoalCount?: number;
  sourceAssessmentId?: number | string;
  sourceAssessmentNo?: string;
  status?: string;
  summary?: string;
  updateTime?: string;
  versionNo?: number;
}

/** 计划目标（focus_iep_goal） */
export interface FocusPlanGoal {
  baselineValue?: string;
  dimensionCode?: string;
  endDate?: string;
  goalDesc?: string;
  goalNo?: string;
  goalType?: string;
  id?: number | string;
  measureFreq?: string;
  measureMethod?: string;
  overdue?: boolean;
  overdueDays?: number;
  ownerName?: string;
  ownerUserId?: number | string;
  planId?: number | string;
  remark?: string;
  sortOrder?: number;
  startDate?: string;
  status?: string;
  targetValue?: string;
}

/** 支持服务（focus_iep_service） */
export interface FocusPlanService {
  durationMin?: number;
  endDate?: string;
  freqDesc?: string;
  id?: number | string;
  place?: string;
  planId?: number | string;
  provider?: string;
  remark?: string;
  serviceName?: string;
  serviceType?: string;
  startDate?: string;
}

/** 版本链条目 */
export interface FocusPlanVersion {
  closeSummary?: string;
  closeTime?: string;
  createTime?: string;
  cycleEnd?: string;
  cycleStart?: string;
  effectiveAt?: string;
  id: number | string;
  isCurrent?: string;
  parentPlanId?: number | string;
  planNo?: string;
  reviseReason?: string;
  sourceAssessmentId?: number | string;
  status?: string;
  versionNo?: number;
}

/** 团队会议摘要 */
export interface FocusPlanMeeting {
  createTime?: string;
  decision?: string;
  guardianAttended?: string;
  hostName?: string;
  id: number | string;
  meetingNo?: string;
  meetingTime?: string;
  place?: string;
  planId?: number | string;
  planVersion?: number;
  status?: string;
}

/** 阶段评量摘要 */
export interface FocusPlanReview {
  auditTime?: string;
  comment?: string;
  id: number | string;
  overallRate?: number | string;
  planId?: number | string;
  planVersion?: number;
  reviewDate?: string;
  reviewerName?: string;
  reviewNo?: string;
  status?: string;
}

/** 计划详情 GET /focus/plan/{id} */
export interface FocusPlanDetail extends FocusPlan {
  childBirthDate?: string;
  childGender?: string;
  goals: FocusPlanGoal[];
  meetings?: FocusPlanMeeting[];
  reviews?: FocusPlanReview[];
  services: FocusPlanService[];
  signRecord?: Record<string, any>;
  sourceAssessmentDate?: string;
  sourceAssessmentTotalScore?: number | string;
  sourceAssessmentType?: string;
  sourceConcerns?: string;
  sourceDimScores?: Record<string, number | string>;
  sourceStrengths?: string;
  versions?: FocusPlanVersion[];
}

/** 可引用评估 GET /focus/assessment/referenceable */
export interface FocusPlanReferenceAssessment {
  assessDate?: string;
  assessType?: string;
  assessmentNo?: string;
  assessorId?: number | string;
  assessorName?: string;
  concerns?: string;
  dimScores?: Record<string, number | string>;
  frameworkVersion?: string;
  id: number | string;
  reviewComment?: string;
  reviewTime?: string;
  strengths?: string;
  submitTime?: string;
  totalScore?: number | string;
}

/** 新建草稿入参 POST /focus/plan/draft */
export interface FocusPlanCreateForm {
  childId: number | string;
  cycleEnd: string;
  cycleStart: string;
  nextReviewDate?: string;
  planType: string;
  remark?: string;
  sourceAssessmentId: number | string;
  summary?: string;
}

/** 更新草稿入参 PUT /focus/plan/draft */
export interface FocusPlanUpdateForm {
  cycleEnd: string;
  cycleStart: string;
  id: number | string;
  nextReviewDate?: string;
  remark?: string;
  sourceAssessmentId: number | string;
  summary?: string;
}

/** 目标新增 / 修改入参 POST / PUT /focus/plan/goal */
export interface FocusPlanGoalForm {
  baselineValue?: string;
  dimensionCode?: string;
  endDate?: string;
  goalDesc: string;
  goalType: string;
  id?: number | string;
  measureFreq?: string;
  measureMethod?: string;
  ownerUserId?: number | string;
  planId?: number | string;
  remark?: string;
  sortOrder?: number;
  startDate?: string;
  status?: string;
  targetValue?: string;
}

/** 服务新增 / 修改入参 POST / PUT /focus/plan/service */
export interface FocusPlanServiceForm {
  durationMin?: number;
  endDate?: string;
  freqDesc?: string;
  id?: number | string;
  place?: string;
  planId?: number | string;
  provider?: string;
  remark?: string;
  serviceName: string;
  serviceType: string;
  startDate?: string;
}

/** 审核入参 POST /focus/plan/{id}/review */
export interface FocusPlanReviewForm {
  comment?: string;
  pass: boolean;
}

/** 签字入参 POST /focus/plan/{id}/sign */
export interface FocusPlanSignForm {
  guardianSign: {
    attachmentId: number | string;
    name: string;
    relation: string;
    time: string;
  };
  orgSign: {
    name: string;
    time: string;
  };
}

/** 签字结果 */
export interface FocusPlanSignResult {
  effectiveAt?: string;
  planId: number | string;
  status?: string;
  versionNo?: number;
}

/** 版本对比字段差异 */
export interface FocusPlanCompareField {
  changed?: boolean;
  field?: string;
  label?: string;
  newValue?: string;
  oldValue?: string;
}

/** 版本对比条目差异 */
export interface FocusPlanCompareItem {
  changeType?: string;
  changes?: FocusPlanCompareField[];
  itemKey?: string;
  summary?: string;
  title?: string;
}

/** 版本对比 GET /focus/plan/compare */
export interface FocusPlanCompare {
  basicChangedCount?: number;
  basicDiffs?: FocusPlanCompareField[];
  childName?: string;
  goalAddedCount?: number;
  goalChangedCount?: number;
  goalDiffs?: FocusPlanCompareItem[];
  goalRemovedCount?: number;
  newId?: number | string;
  newPlanNo?: string;
  newStatus?: string;
  newVersionNo?: number;
  oldId?: number | string;
  oldPlanNo?: string;
  oldStatus?: string;
  oldVersionNo?: number;
  planType?: string;
  serviceAddedCount?: number;
  serviceChangedCount?: number;
  serviceDiffs?: FocusPlanCompareItem[];
  serviceRemovedCount?: number;
}

/** 执行看板 GET /focus/plan/{id}/board */
export interface FocusPlanBoard {
  cycleEnd?: string;
  cycleStart?: string;
  generatedAt?: string;
  goalStatusCounts?: Record<string, number>;
  goals?: FocusPlanGoal[];
  nextReviewDate?: string;
  overdueGoals?: FocusPlanGoal[];
  overdueTips?: string[];
  planId: number | string;
  planNo?: string;
  status?: string;
  trainingMinutes?: number;
  trainingSessionCount?: number;
  versionNo?: number;
  weeklyCompletedCount?: number;
  weeklyPlanCompletionRate?: null | number | string;
  weeklyPlannedCount?: number;
}

/** 计划分页列表 GET /focus/plan/list */
export async function getFocusPlanListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusPlan>>(
    '/focus/plan/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        planNo: formValues?.planNo || undefined,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        planType: formValues?.planType || undefined,
        status: formValues?.status || undefined,
        isCurrent: formValues?.isCurrent || undefined,
        dueSoon: formValues?.dueSoon || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 计划详情 GET /focus/plan/{id} */
export async function getFocusPlanDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusPlanDetail }>(
    `/focus/plan/${id}`,
  );
  if (!res.data) {
    throw new Error('计划详情不存在');
  }
  return res.data;
}

/** 可引用已完成评估 GET /focus/assessment/referenceable */
export async function getFocusPlanReferenceAssessmentsApi(
  childId: number | string,
) {
  const res = await requestClient.get<{
    data?: FocusPlanReferenceAssessment[];
  }>('/focus/assessment/referenceable', { params: { childId } });
  return res.data ?? [];
}

/** 新建计划草稿 POST /focus/plan/draft */
export async function createFocusPlanDraftApi(data: FocusPlanCreateForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/plan/draft',
    data,
  );
  return res.data;
}

/** 更新计划草稿基础信息 PUT /focus/plan/draft */
export async function updateFocusPlanDraftApi(data: FocusPlanUpdateForm) {
  return requestClient.put('/focus/plan/draft', data);
}

/** 新增目标 POST /focus/plan/goal */
export async function addFocusPlanGoalApi(data: FocusPlanGoalForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/plan/goal',
    data,
  );
  return res.data;
}

/** 修改目标 PUT /focus/plan/goal */
export async function updateFocusPlanGoalApi(data: FocusPlanGoalForm) {
  return requestClient.put('/focus/plan/goal', data);
}

/** 删除目标 DELETE /focus/plan/goal/{goalId} */
export async function deleteFocusPlanGoalApi(goalId: number | string) {
  return requestClient.delete(`/focus/plan/goal/${goalId}`);
}

/** 新增支持服务 POST /focus/plan/service */
export async function addFocusPlanServiceApi(data: FocusPlanServiceForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/plan/service',
    data,
  );
  return res.data;
}

/** 修改支持服务 PUT /focus/plan/service */
export async function updateFocusPlanServiceApi(data: FocusPlanServiceForm) {
  return requestClient.put('/focus/plan/service', data);
}

/** 删除支持服务 DELETE /focus/plan/service/{id} */
export async function deleteFocusPlanServiceApi(id: number | string) {
  return requestClient.delete(`/focus/plan/service/${id}`);
}

/** 提交审议 POST /focus/plan/{id}/submit */
export async function submitFocusPlanApi(id: number | string) {
  return requestClient.post(`/focus/plan/${id}/submit`);
}

/** 审核 POST /focus/plan/{id}/review */
export async function reviewFocusPlanApi(
  id: number | string,
  data: FocusPlanReviewForm,
) {
  return requestClient.post(`/focus/plan/${id}/review`, data);
}

/** 签字生效 POST /focus/plan/{id}/sign */
export async function signFocusPlanApi(
  id: number | string,
  data: FocusPlanSignForm,
) {
  const res = await requestClient.post<{ data?: FocusPlanSignResult }>(
    `/focus/plan/${id}/sign`,
    data,
  );
  return res.data;
}

/** 发起修订 POST /focus/plan/{id}/revise，返回新草稿 id */
export async function reviseFocusPlanApi(
  id: number | string,
  data: { reason: string },
) {
  const res = await requestClient.post<{ data?: number | string }>(
    `/focus/plan/${id}/revise`,
    data,
  );
  return res.data;
}

/** 结案 POST /focus/plan/{id}/close */
export async function closeFocusPlanApi(
  id: number | string,
  data: { closeSummary: string },
) {
  return requestClient.post(`/focus/plan/${id}/close`, data);
}

/** 版本链 GET /focus/plan/{id}/versions */
export async function getFocusPlanVersionsApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusPlanVersion[] }>(
    `/focus/plan/${id}/versions`,
  );
  return res.data ?? [];
}

/** 版本对比 GET /focus/plan/compare */
export async function compareFocusPlanApi(params: {
  newId: number | string;
  oldId: number | string;
}) {
  const res = await requestClient.get<{ data?: FocusPlanCompare }>(
    '/focus/plan/compare',
    { params },
  );
  if (!res.data) {
    throw new Error('版本对比数据为空');
  }
  return res.data;
}

/** 执行看板 GET /focus/plan/{id}/board */
export async function getFocusPlanBoardApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusPlanBoard }>(
    `/focus/plan/${id}/board`,
  );
  if (!res.data) {
    throw new Error('执行看板数据为空');
  }
  return res.data;
}
