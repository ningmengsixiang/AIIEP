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

/** 儿童主档（focus_child，敏感字段一律脱敏返回） */
export interface FocusChild {
  archiveTime?: string;
  birthDate?: string;
  certNoMask?: string;
  certType?: string;
  childNo?: string;
  className?: string;
  closeReason?: string;
  closeTime?: string;
  consentStatus?: string;
  createTime?: string;
  deptId?: number | string;
  deptName?: string;
  disabilityTags?: string;
  gender?: string;
  guardianNameMask?: string;
  guardianPhoneMask?: string;
  guardianRelation?: string;
  id: number | string;
  intakeDate?: string;
  name?: string;
  primaryUserId?: number | string;
  primaryUserName?: string;
  remark?: string;
  rescueEligible?: string;
  source?: string;
  status?: string;
  tenantId?: string;
}

/** 个案团队成员 */
export interface FocusChildMember {
  id?: number | string;
  isPrimary?: string;
  memberRole?: string;
  remark?: string;
  userId?: number | string;
  userName?: string;
}

/** 同意摘要 */
export interface FocusChildConsentBrief {
  consentNo?: string;
  consentType?: string;
  expireDate?: string;
  id?: number | string;
  scope?: number;
  signTime?: string;
  status?: string;
}

/** 在训计划摘要 */
export interface FocusChildPlanBrief {
  cycleEnd?: string;
  cycleStart?: string;
  id?: number | string;
  isCurrent?: string;
  planNo?: string;
  planType?: string;
  status?: string;
  versionNo?: string;
}

/** 儿童档案详情 */
export interface FocusChildDetail extends FocusChild {
  consents?: FocusChildConsentBrief[];
  members?: FocusChildMember[];
  plans?: FocusChildPlanBrief[];
}

/** 查重命中项 */
export interface FocusChildDuplicate {
  birthDate?: string;
  certNoMask?: string;
  childNo?: string;
  id: number | string;
  name?: string;
  status?: string;
}

/** 敏感字段明文（查看即写 view_field 审计） */
export interface FocusChildSensitive {
  certNo?: string;
  guardianName?: string;
  guardianPhone?: string;
}

/** 档案完整性检查项 */
export interface FocusChildArchiveCheckItem {
  code: string;
  hint?: string;
  label: string;
}

/** 档案完整性检查结果 */
export interface FocusChildArchiveCheck {
  checkedAt?: string;
  done?: FocusChildArchiveCheckItem[];
  missing?: FocusChildArchiveCheckItem[];
  passed: boolean;
}

/** 档案包导出结果 */
export interface FocusChildExport {
  expireSeconds?: number;
  exportedAt?: string;
  fileName?: string;
  ossId?: number | string;
  url?: string;
  watermark?: string;
}

/** 新增 / 编辑儿童档案入参（明文敏感字段仅在提交时传输） */
export interface FocusChildForm {
  birthDate?: string;
  certNo?: string;
  certType?: string;
  className?: string;
  deptId?: number | string;
  disabilityTags?: string;
  gender?: string;
  guardianName?: string;
  guardianPhone?: string;
  guardianRelation?: string;
  id?: number | string;
  intakeDate?: string;
  name?: string;
  primaryUserId?: number | string;
  remark?: string;
  rescueEligible?: string;
}

/** 表单选项：部门 */
export interface FocusChildDeptOption {
  deptId: number | string;
  deptName: string;
  parentId?: number | string;
}

/** 表单选项：用户（含推荐的成员角色） */
export interface FocusChildUserOption {
  deptId?: number | string;
  memberRole?: string;
  nickName?: string;
  roleKeys?: string;
  userId: number | string;
  userName?: string;
}

/** 表单选项（GET /focus/child/options） */
export interface FocusChildOptions {
  depts: FocusChildDeptOption[];
  users: FocusChildUserOption[];
}

/** 儿童档案表单选项 GET /focus/child/options */
export async function getFocusChildOptionsApi() {
  const res = await requestClient.get<{ data?: FocusChildOptions }>(
    '/focus/child/options',
  );
  return res.data ?? { depts: [], users: [] };
}

/** 状态动作类型 */
export type FocusChildAction =
  | 'archive'
  | 'close'
  | 'invalidate'
  | 'pause'
  | 'resume';

/** 儿童档案分页列表 GET /focus/child/list（后端按负责关系过滤） */
export async function getFocusChildListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusChild>>(
    '/focus/child/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        name: formValues?.name || undefined,
        childNo: formValues?.childNo || undefined,
        status: formValues?.status || undefined,
        deptId: formValues?.deptId || undefined,
        consentStatus: formValues?.consentStatus || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 儿童档案详情 GET /focus/child/{id}（含成员、同意摘要、计划摘要） */
export async function getFocusChildDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusChildDetail }>(
    `/focus/child/${id}`,
  );
  return res.data;
}

/** 查重提示 GET /focus/child/check-duplicate（姓名 + 出生日期 + 证件后四位） */
export async function checkFocusChildDuplicateApi(
  name: string,
  birthDate: string,
  certTail?: string,
) {
  const res = await requestClient.get<{ data?: FocusChildDuplicate[] }>(
    '/focus/child/check-duplicate',
    {
      params: {
        name,
        birthDate,
        certTail: certTail || undefined,
      },
    },
  );
  return res.data ?? [];
}

/** 新增儿童档案 POST /focus/child */
export async function addFocusChildApi(data: FocusChildForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/child',
    data,
  );
  return res.data;
}

/** 编辑儿童档案基础信息 PUT /focus/child（归档后只读） */
export async function updateFocusChildApi(data: FocusChildForm) {
  return requestClient.put('/focus/child', data);
}

/** 保存主责与团队成员 PUT /focus/child/members（至少 1 名主责） */
export async function saveFocusChildMembersApi(
  childId: number | string,
  members: FocusChildMember[],
) {
  return requestClient.put('/focus/child/members', {
    childId,
    members: members.map((m) => ({
      userId: m.userId,
      memberRole: m.memberRole,
      isPrimary: m.isPrimary,
      remark: m.remark,
    })),
  });
}

/** 状态动作 POST /focus/child/{id}/{action} */
export async function focusChildActionApi(
  id: number | string,
  action: FocusChildAction,
  body?: { ignoreIncomplete?: boolean; reason?: string },
) {
  const res = await requestClient.post<{
    data?: FocusChildArchiveCheck;
  }>(`/focus/child/${id}/${action}`, body ?? {});
  return res.data;
}

/** 档案完整性检查 GET /focus/child/archive-check/{id} */
export async function getFocusChildArchiveCheckApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusChildArchiveCheck }>(
    `/focus/child/archive-check/${id}`,
  );
  return res.data;
}

/** 导出档案包 POST /focus/child/export/{id}（返回 OSS 预签名链接，15 分钟有效） */
export async function exportFocusChildApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusChildExport }>(
    `/focus/child/export/${id}`,
  );
  return res.data;
}

/** 查看敏感字段明文 GET /focus/child/{id}/sensitive（写 view_field 审计） */
export async function getFocusChildSensitiveApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusChildSensitive }>(
    `/focus/child/${id}/sensitive`,
  );
  return res.data;
}

/** 360° 档案 · 能力维度 */
export interface FocusChildProfileDimension {
  dimensionCode: string;
  dimensionName: string;
  maxScore?: string;
  baselineScore?: string;
  latestScore?: string;
  baselineRatio?: string;
  latestRatio?: string;
  delta?: string;
  levelLabel?: string;
}

/** 360° 档案 · 评估趋势点 */
export interface FocusChildProfileAssessmentPoint {
  assessmentId: number | string;
  assessmentNo?: string;
  assessType?: string;
  assessTypeLabel?: string;
  assessDate?: string;
  totalScore?: string;
  ratios?: Record<string, string>;
}

/** 360° 档案 · 周训练趋势点 */
export interface FocusChildProfileTrainingWeek {
  weekStart: string;
  label: string;
  sessionCount: number;
  minutes: number;
  days: number;
  completionRate?: null | string;
}

/** 360° 档案 · 当前计划 */
export interface FocusChildProfilePlan {
  id: number | string;
  planNo?: string;
  planType?: string;
  planTypeLabel?: string;
  versionNo?: number;
  status?: string;
  statusLabel?: string;
  cycleStart?: string;
  cycleEnd?: string;
  nextReviewDate?: string;
  effectiveAt?: string;
  summary?: string;
  itemCount?: number;
  runningItemCount?: number;
}

export interface FocusChildProfileGoal {
  id: number | string;
  goalNo?: string;
  goalType?: string;
  dimensionCode?: string;
  dimensionName?: string;
  goalDesc?: string;
  baselineValue?: string;
  targetValue?: string;
  status?: string;
  statusLabel?: string;
  achieveLevel?: null | string;
  achieveLabel?: null | string;
}

export interface FocusChildProfileReview {
  id: number | string;
  reviewNo?: string;
  planNo?: string;
  planVersion?: number;
  reviewDate?: string;
  status?: string;
  statusLabel?: string;
  overallRate?: string;
  comment?: string;
}

export interface FocusChildProfileObservation {
  id: number | string;
  scene?: string;
  sceneLabel?: string;
  content?: string;
  obsTime?: string;
  recorderName?: string;
}

export interface FocusChildProfileSession {
  id: number | string;
  startTime?: string;
  durationSec?: number;
  levelName?: string;
  planItemNo?: string;
  accuracy?: string;
  completion?: string;
}

export interface FocusChildProfileTimeline {
  occurredAt?: string;
  type?: string;
  title?: string;
  description?: string;
}

/** 儿童 360° 全景档案 */
export interface FocusChildProfile {
  childId: number | string;
  ageMonths?: number;
  trainingDays?: number;
  totalSessions?: number;
  totalMinutes?: number;
  completionRate?: string;
  assessmentCount?: number;
  observationCount?: number;
  reportCount?: number;
  baselineScore?: string;
  latestScore?: string;
  scoreDelta?: string;
  goalRate?: string;
  achievedGoalCount?: number;
  totalGoalCount?: number;
  dimensions?: FocusChildProfileDimension[];
  assessmentTrend?: FocusChildProfileAssessmentPoint[];
  trainingTrend?: FocusChildProfileTrainingWeek[];
  currentPlan?: FocusChildProfilePlan;
  goals?: FocusChildProfileGoal[];
  reviews?: FocusChildProfileReview[];
  observations?: FocusChildProfileObservation[];
  recentSessions?: FocusChildProfileSession[];
  timeline?: FocusChildProfileTimeline[];
}

/** 儿童 360° 全景档案 GET /focus/child/{id}/profile */
export async function getFocusChildProfileApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusChildProfile }>(
    `/focus/child/${id}/profile`,
  );
  return res.data;
}
