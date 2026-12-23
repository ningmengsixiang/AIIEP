import { request } from '#/api/request';

export interface ParentProfile {
  guardianId: number;
  phoneMask: string;
  name?: string;
  nameMask?: string;
  relation?: string;
  relationLabel: string;
  status: string;
  statusLabel: string;
  privacyAgreed: boolean;
  privacyAgreedAt?: string;
  lastLoginAt?: string;
  childrenCount: number;
  primaryGuardian: boolean;
  privacyPolicyVersion: string;
  notifyPref: Record<string, any>;
}

export interface ParentLoginResult {
  token: string;
  tokenType: string;
  expireIn: number;
  guardianId: number;
  phoneMask: string;
  name?: string;
  relation?: string;
  relationLabel: string;
  privacyAgreed: boolean;
  privacyPolicyVersion: string;
  childrenCount: number;
  firstLogin: boolean;
  devCode?: string;
}

export interface ParentChild {
  bindingId: number;
  childId: number;
  childNo: string;
  nameMask: string;
  gender?: string;
  genderLabel?: string;
  birthDate?: string;
  age?: number;
  childStatus?: string;
  childStatusLabel?: string;
  institutionName?: string;
  bindSource?: string;
  bindSourceLabel?: string;
  isPrimary: boolean;
  isPrimaryLabel: string;
  status: string;
  statusLabel: string;
  bindAt?: string;
  unbindAt?: string;
  unbindReason?: string;
  permissions: string[];
  permissionLabels: string[];
}

export interface ParentGrantAccess {
  id: number;
  operatorMask: string;
  scopeKey?: string;
  scopeLabel: string;
  accessTime?: string;
  accessDesc?: string;
}

export interface ParentGrant {
  id: number;
  grantNo: string;
  childId: number;
  childNameMask: string;
  fromTenantId: string;
  fromTenantName: string;
  toTenantId: string;
  toTenantName: string;
  scopes: number[];
  scopeLabels: string[];
  shareDays: number;
  startTime?: string;
  expireAt?: string;
  remainingDays: number;
  status: string;
  statusLabel: string;
  receiverConfirmed: boolean;
  receiverConfirmedAt?: string;
  renewCount: number;
  lastRenewAt?: string;
  purpose?: string;
  revokeReason?: string;
  accessCount: number;
  recentAccesses: ParentGrantAccess[];
  canOperate: boolean;
  isPrimary: boolean;
  renewMaxed: boolean;
  maxRenewDays: number;
}

export interface ParentMessage {
  id: string;
  type: string;
  typeLabel: string;
  title: string;
  content: string;
  time?: string;
  read: boolean;
  link?: string;
  quietSuppressed?: boolean;
}

export function sendCodeApi(phone: string) {
  return request<{ expireSeconds: number; resendAfter: number; devCode?: string }>({
    method: 'POST',
    url: '/parent/auth/send-code',
    data: { phone },
  });
}

export function loginApi(data: { phone: string; code: string; privacyAgreed?: boolean }) {
  return request<ParentLoginResult>({
    method: 'POST',
    url: '/parent/auth/login',
    data,
  });
}

export function logoutApi() {
  return request<void>({ method: 'POST', url: '/parent/auth/logout' });
}

export function getMeApi() {
  return request<ParentProfile>({ method: 'GET', url: '/parent/me' });
}

export function updateMeApi(data: { name?: string; relation?: string }) {
  return request<ParentProfile>({ method: 'PUT', url: '/parent/me', data });
}

export function updateNotifyPrefApi(data: Record<string, any>) {
  return request<ParentProfile>({ method: 'PUT', url: '/parent/me/notify-pref', data });
}

export function agreePrivacyApi() {
  return request<ParentProfile>({ method: 'POST', url: '/parent/me/privacy-agree' });
}

export function closeAccountApi(data: { confirm: boolean; reason?: string }) {
  return request<void>({ method: 'POST', url: '/parent/me/close', data });
}

export function getChildrenApi() {
  return request<ParentChild[]>({ method: 'GET', url: '/parent/children' });
}

export function bindChildApi(data: { code: string; source?: string }) {
  return request<ParentChild>({ method: 'POST', url: '/parent/bind', data });
}

export function unbindChildApi(bindingId: number, data: { confirm: boolean; reason?: string }) {
  return request<void>({ method: 'POST', url: `/parent/children/${bindingId}/unbind`, data });
}

export function setPrimaryApi(bindingId: number) {
  return request<ParentChild>({ method: 'POST', url: `/parent/children/${bindingId}/primary` });
}

export function getConsentsApi(childId: number) {
  return request<any[]>({ method: 'GET', url: `/parent/children/${childId}/consents` });
}

export function getGrantsApi() {
  return request<ParentGrant[]>({ method: 'GET', url: '/parent/grants' });
}

export function revokeGrantApi(grantId: number, data: { confirm: boolean; reason?: string }) {
  return request<ParentGrant>({ method: 'POST', url: `/parent/grants/${grantId}/revoke`, data });
}

export function renewGrantApi(grantId: number, data: { confirm: boolean; additionalDays: number }) {
  return request<ParentGrant>({ method: 'POST', url: `/parent/grants/${grantId}/renew`, data });
}

export function getMessagesApi(unreadOnly?: boolean) {
  return request<ParentMessage[]>({
    method: 'GET',
    url: '/parent/messages',
    params: unreadOnly ? { unreadOnly: true } : undefined,
  });
}

export function readMessageApi(id: string) {
  return request<{ messageId: string; read: boolean; unreadCount: number }>({
    method: 'POST',
    url: `/parent/messages/${encodeURIComponent(id)}/read`,
  });
}
// ==================== T32 家庭任务 / 打卡 / 督导 ====================

export interface ParentTaskCheckin {
  id: string;
  taskId: string;
  guardianId: string;
  guardianName?: string;
  completion: string;
  completionLabel: string;
  contentText?: string;
  mediaIds: string[];
  imageIds: string[];
  videoIds: string[];
  mediaDurationSec?: number;
  checkinAt?: string;
  isLate?: string;
  lateFlag?: string;
  auditRemark?: string;
  createTime?: string;
}

export interface ParentTaskComment {
  id: string;
  taskId: string;
  checkinId?: string;
  authorId: string;
  authorType: 'therapist' | 'parent' | string;
  authorName: string;
  content?: string;
  voiceFileId?: string;
  createTime?: string;
}

export interface ParentSupervision {
  id: string;
  guardianId: string;
  childId: string;
  childNameMask?: string;
  preferSlots: string[];
  questionDesc: string;
  status: string;
  statusLabel: string;
  confirmTime?: string;
  way?: string;
  wayLabel?: string;
  therapistId?: string;
  therapistName?: string;
  cancelReason?: string;
  createTime?: string;
  updateTime?: string;
}

export interface ParentHomeTask {
  id: string;
  taskNo: string;
  childId: string;
  childNameMask?: string;
  childNo?: string;
  goalId?: string;
  goalNo?: string;
  goalDesc?: string;
  issuerName?: string;
  sourceType?: string;
  sourceLabel?: string;
  title: string;
  description?: string;
  mediaIds: string[];
  imageIds: string[];
  videoIds: string[];
  frequency?: string;
  suggestDurationMin?: number;
  dueDate?: string;
  checkinRequire?: string;
  status: string;
  statusLabel: string;
  batchId?: string;
  dataSourceLabel?: string;
  createTime?: string;
  updateTime?: string;
  deadline?: string;
  lateDeadline?: string;
  lateWindow?: boolean;
  canCheckin?: boolean;
  canEdit?: boolean;
  canClose?: boolean;
  canComment?: boolean;
  checkinCount?: number;
  commentCount?: number;
  hasCheckin?: boolean;
  completion?: string;
  completionLabel?: string;
  checkinAt?: string;
  isLate?: boolean;
  lateFlag?: boolean;
  commented?: boolean;
  checkins?: ParentTaskCheckin[];
  comments?: ParentTaskComment[];
  appointments?: ParentSupervision[];
  bound?: boolean;
  consentHomeTask?: boolean;
  consentSupervision?: boolean;
}

export interface ParentTaskListResult {
  tab: string;
  list: ParentHomeTask[];
  counts: { today: number; pending: number; done: number; all: number };
  total: number;
}

export interface ParentTaskCounts {
  today: number;
  pending: number;
  done: number;
  all: number;
}

export function getParentTasksApi(params?: { tab?: string; status?: string; childId?: string }) {
  return request<ParentTaskListResult>({ method: 'GET', url: '/parent/tasks', params });
}

export function getParentTaskDetailApi(id: string) {
  return request<ParentHomeTask>({ method: 'GET', url: `/parent/tasks/${encodeURIComponent(id)}` });
}

export function submitTaskCheckinApi(
  id: string,
  data: {
    completion: string;
    contentText?: string;
    mediaIds?: string[];
    mediaDurationSec?: number;
    purposeAck?: boolean;
  },
) {
  return request<ParentHomeTask>({
    method: 'POST',
    url: `/parent/tasks/${encodeURIComponent(id)}/checkin`,
    data,
  });
}

export function appendTaskMessageApi(id: string, data: { content: string }) {
  return request<ParentHomeTask>({
    method: 'POST',
    url: `/parent/tasks/${encodeURIComponent(id)}/message`,
    data,
  });
}

export function applySupervisionApi(
  taskId: string,
  data: { preferSlots: string[]; questionDesc: string },
) {
  return request<ParentSupervision>({
    method: 'POST',
    url: `/parent/tasks/${encodeURIComponent(taskId)}/supervision`,
    data,
  });
}

export function getSupervisionsApi(childId?: string) {
  return request<ParentSupervision[]>({
    method: 'GET',
    url: '/parent/supervisions',
    params: childId ? { childId } : undefined,
  });
}

export function cancelSupervisionApi(id: string, data: { reason: string }) {
  return request<ParentSupervision>({
    method: 'POST',
    url: `/parent/supervisions/${encodeURIComponent(id)}/cancel`,
    data,
  });
}

export function uploadParentMediaApi(file: File, kind?: 'image' | 'video') {
  const form = new FormData();
  form.append('file', file);
  if (kind) form.append('kind', kind);
  return request<{ fileId: string; url: string; originalName?: string; mediaType: string; size: number }>({
    method: 'POST',
    url: '/parent/files/upload',
    data: form,
  });
}

export function parentMediaUrl(fileId: string) {
  const base = (import.meta.env.VITE_GLOB_API_URL as string) || '/prod-api';
  return `${base.replace(/\/$/, '')}/media/${fileId}`;
}

/* ===== T33 居家指导库与家庭观察 ===== */
export interface ParentGuidance {
  id: number;
  title: string;
  dimension: string;
  dimensionLabel: string;
  ageMin?: number;
  ageMax?: number;
  ageRange: string;
  sceneTags: string[];
  contentType: string;
  contentTypeLabel: string;
  mediaIds: string[];
  mediaUrls: string[];
  body: string;
  viewCount: number;
  isAiGenerated?: string;
  aiFlag?: string;
  updateTime?: string;
}

export interface ParentGuidanceListResult {
  list: ParentGuidance[];
  total: number;
  pageNum: number;
  pageSize: number;
}

export interface ParentFamilyObservation {
  id: number;
  childId: number;
  childNo?: string;
  childNameMask?: string;
  guardianId?: number;
  guardianNameMask?: string;
  scene: string;
  sceneLabel: string;
  behaviorTags: string[];
  behaviorLabels: string[];
  freqOrDuration: string;
  contextDesc: string;
  photoFileIds: string[];
  photoUrls: string[];
  status: string;
  statusLabel: string;
  reviewerName?: string;
  reviewComment?: string;
  mirrorObservationId?: number;
  dataSource?: string;
  createTime?: string;
  updateTime?: string;
}

export function getParentLibraryApi(params?: {
  dimension?: string;
  age?: number;
  scene?: string;
  keyword?: string;
  pageNum?: number;
  pageSize?: number;
}) {
  return request<ParentGuidanceListResult>({ method: 'GET', url: '/parent/library', params });
}

export function getParentLibraryDetailApi(id: string) {
  return request<ParentGuidance>({
    method: 'GET',
    url: `/parent/library/${encodeURIComponent(id)}`,
  });
}

export function getParentFamilyObservationsApi(childId?: string) {
  return request<ParentFamilyObservation[]>({
    method: 'GET',
    url: '/parent/family-observations',
    params: childId ? { childId } : undefined,
  });
}

export function submitParentFamilyObservationApi(data: {
  childId: number;
  scene: string;
  behaviorTags: string[];
  freqOrDuration: string;
  contextDesc: string;
  photoFileIds?: string[];
}) {
  return request<ParentFamilyObservation>({
    method: 'POST',
    url: '/parent/family-observations',
    data,
  });
}

/* ===== T34 家长版报告 / 计划签字、家庭摘要与通知元信息 ===== */
export interface ParentSignInfo {
  confirm?: boolean;
  method?: string;
  signImageFileId?: string;
  guardianId?: number | string;
  guardianName?: string;
  signerName?: string;
  name?: string;
  relation?: string;
  signedAt?: string;
  reason?: string;
}

export interface ParentFamilySummary {
  childId: number;
  childNo?: string;
  childNameMask?: string;
  weekStart: string;
  weekEnd: string;
  taskCount: number;
  checkinCount: number;
  completedCount: number;
  completionRate: number;
  commentCount: number;
  observationCount: number;
  reviewedObservationCount: number;
  topTags: { code: string; label: string; count: number }[];
  summaryText: string;
  compliance: string;
}

export interface ParentReport {
  id: number | string;
  reportNo: string;
  childId: number | string;
  childNo?: string;
  childNameMask?: string;
  reportType?: string;
  reportTypeLabel: string;
  periodStart?: string;
  periodEnd?: string;
  signedAt?: string;
  suggestions?: string;
  parentSigned: boolean;
  parentSign: ParentSignInfo;
  snapshot: Record<string, any>;
  compliance: string;
  status?: string;
  statusLabel?: string;
}

export interface ParentPlanGoal {
  id: number | string;
  goalNo?: string;
  goalType?: string;
  goalTypeLabel: string;
  dimensionCode?: string;
  goalDesc: string;
  baselineValue?: string;
  targetValue?: string;
  measureMethod?: string;
  measureMethodLabel?: string;
  measureFreq?: string;
  startDate?: string;
  endDate?: string;
  status?: string;
  statusLabel?: string;
}

export interface ParentPlan {
  id: number | string;
  planNo: string;
  planType?: string;
  planTypeLabel: string;
  versionNo?: number;
  childId: number | string;
  childNo?: string;
  childNameMask?: string;
  cycleStart?: string;
  cycleEnd?: string;
  status?: string;
  statusLabel?: string;
  summary?: string;
  nextReviewDate?: string;
  effectiveAt?: string;
  parentSigned: boolean;
  parentSign: ParentSignInfo;
  guardianSign?: ParentSignInfo | null;
  orgSign?: ParentSignInfo | null;
  canSign: boolean;
  goals: ParentPlanGoal[];
  compliance: string;
}

export interface ParentNotifyMeta {
  guardianId: number | string;
  enabled: boolean;
  frequency: string;
  quietStart: string;
  quietEnd: string;
  inappEnabled: boolean;
  templateEnabled: boolean;
  quietNow: boolean;
  serverTime: string;
  boundChildren: number;
}

export interface ParentSignPayload {
  confirm: boolean;
  method: 'checkbox' | 'handwriting';
  signImageFileId?: string;
  guardianName?: string;
}

export function getParentReportsApi(childId?: number | string) {
  return request<ParentReport[]>({
    method: 'GET',
    url: '/parent/reports',
    params: childId ? { childId } : undefined,
  });
}

export function getParentReportDetailApi(id: number | string) {
  return request<ParentReport>({
    method: 'GET',
    url: `/parent/reports/${encodeURIComponent(String(id))}`,
  });
}

export function signParentReportApi(id: number | string, data: ParentSignPayload) {
  return request<ParentReport>({
    method: 'POST',
    url: `/parent/reports/${encodeURIComponent(String(id))}/sign`,
    data,
  });
}

export function getParentPlansApi(childId?: number | string) {
  return request<ParentPlan[]>({
    method: 'GET',
    url: '/parent/plans',
    params: childId ? { childId } : undefined,
  });
}

export function getParentPlanDetailApi(id: number | string) {
  return request<ParentPlan>({
    method: 'GET',
    url: `/parent/plans/${encodeURIComponent(String(id))}`,
  });
}

export function signParentPlanApi(id: number | string, data: ParentSignPayload) {
  return request<ParentPlan>({
    method: 'POST',
    url: `/parent/plans/${encodeURIComponent(String(id))}/sign`,
    data,
  });
}

export function getParentFamilySummaryApi(childId: number | string, weekStart?: string) {
  return request<ParentFamilySummary>({
    method: 'GET',
    url: `/parent/children/${encodeURIComponent(String(childId))}/family-summary`,
    params: weekStart ? { weekStart } : undefined,
  });
}

export function getMessagesMetaApi() {
  return request<ParentNotifyMeta>({ method: 'GET', url: '/parent/messages/meta' });
}

// ==================== T35-T37 早期筛查：同意拍摄 / 三档报告 / 转介 ====================

export interface ParentConsentRecord {
  id: string;
  consentNo: string;
  consentType: string;
  scope: number;
  scopeWithdrawJson?: string;
  scopeLabels: string[];
  versionNo?: string;
  signerName?: string;
  signerRelation?: string;
  signTime?: string;
  expireDate?: string;
  status: string;
  statusLabel?: string;
  withdrawReason?: string;
  withdrawTime?: string;
}

export interface ParentScreenRecord {
  id: string;
  screenNo: string;
  status: string;
  statusLabel: string;
  resultLevel?: string;
  resultLabel?: string;
  videoDeleted?: boolean;
  createdAt?: string;
}

export interface ParentScreenDim {
  code: string;
  name: string;
  score: number;
}

export interface ParentScreenClip {
  startSec: number;
  label?: string;
  note?: string;
}

export interface ParentScreenDetail extends ParentScreenRecord {
  childId: string;
  childNameMask: string;
  guardianPhoneMask?: string;
  birthDate?: string;
  consentId?: string;
  consentSnapshot?: Record<string, any>;
  avgScore?: number;
  dimScores: ParentScreenDim[];
  clipsAvailable: boolean;
  clips: ParentScreenClip[];
  nextSteps?: string;
  statement: string;
  compliance?: string;
  failReason?: string;
  retryCount?: number;
  canRetry?: boolean;
  videoDeleted: boolean;
  videoDeleteReason?: string;
  videoDeleteReasonLabel?: string;
  videoDeletedAt?: string;
  videoRetentionDays?: number;
  videoExpireAt?: string;
  canDeleteVideo?: boolean;
  uploadDurationSec?: number;
  videoQuality?: Record<string, any>;
  analysisStartedAt?: string;
  analysisFinishedAt?: string;
  createdAt?: string;
}

export interface ParentScreenVideoToken {
  jobId: string;
  bucket: string;
  uploadToken: string;
  partSize: number;
  chunkUrl: string;
  expiresIn: number;
  expiresAt: number;
  maxRetentionDays: number;
}

export interface ParentScreenReferralOrg {
  tenantId: string;
  orgName: string;
  orgType: string;
  orgTypeLabel: string;
  intro?: string;
}

export interface ParentScreenReferral {
  id: string;
  referralNo: string;
  screenId: string;
  childId: string;
  toTenantId: string;
  orgName?: string;
  shareScope: string;
  shareScopeLabel: string;
  shareDays: number;
  purpose?: string;
  status: string;
  statusLabel: string;
  expireAt?: string;
  grantId?: string;
  rejectReason?: string;
  createdAt?: string;
}

export function signConsentApi(
  childId: number | string,
  data: { scopeBit?: number; scope?: number; signerName?: string; signerRelation?: string; versionNo?: string },
) {
  return request<ParentConsentRecord>({
    method: 'POST',
    url: `/parent/children/${encodeURIComponent(String(childId))}/consents`,
    data,
  });
}

export function withdrawConsentApi(consentId: number | string, data: { reason: string; scopeBit?: number }) {
  return request<ParentConsentRecord>({
    method: 'POST',
    url: `/parent/consents/${encodeURIComponent(String(consentId))}/withdraw`,
    data,
  });
}

export function getScreenRecordsApi(childId: number | string) {
  return request<ParentScreenRecord[]>({
    method: 'GET',
    url: '/parent/screen/records',
    params: { childId },
  });
}

export function createScreenRecordApi(data: { childId: number | string; birthDate?: string; guardianPhone?: string }) {
  return request<ParentScreenDetail>({
    method: 'POST',
    url: '/parent/screen/records',
    data,
  });
}

export function createScreenVideoTokenApi(recordId: number | string) {
  return request<ParentScreenVideoToken>({
    method: 'POST',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/video-token`,
    data: {},
  });
}

export function uploadScreenChunkApi(jobId: string, formData: FormData) {
  return request<{ jobId: string; chunkIndex: number; totalChunks: number; assembled: boolean; fileSize?: number }>({
    method: 'POST',
    url: `/parent/screen/uploads/${encodeURIComponent(jobId)}/chunks`,
    data: formData,
  });
}

export function submitScreenRecordApi(
  recordId: number | string,
  data: {
    durationSec: number;
    lightingScore: number;
    faceDetected: boolean;
    occluded: boolean;
    blurScore: number;
  },
) {
  return request<ParentScreenDetail>({
    method: 'POST',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/submit`,
    data,
  });
}

export function getScreenRecordDetailApi(recordId: number | string) {
  return request<ParentScreenDetail>({
    method: 'GET',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}`,
  });
}

export function deleteScreenVideoApi(recordId: number | string) {
  return request<ParentScreenDetail>({
    method: 'DELETE',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/video`,
  });
}

export function getScreenVideoUrlApi(recordId: number | string) {
  return request<{ url: string; expiresIn?: number }>({
    method: 'GET',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/video-url`,
  });
}

export function retryScreenRecordApi(recordId: number | string) {
  return request<ParentScreenDetail>({
    method: 'POST',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/retry`,
  });
}

export function getScreenReferralOrgsApi(recordId: number | string) {
  return request<ParentScreenReferralOrg[]>({
    method: 'GET',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/referral-orgs`,
  });
}

export function getScreenReferralsApi(recordId: number | string) {
  return request<ParentScreenReferral[]>({
    method: 'GET',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/referrals`,
  });
}

export function createScreenReferralApi(
  recordId: number | string,
  data: { toTenantId: string; shareScope: number; shareDays: number; purpose?: string },
) {
  return request<ParentScreenReferral>({
    method: 'POST',
    url: `/parent/screen/records/${encodeURIComponent(String(recordId))}/referrals`,
    data,
  });
}

export function confirmScreenReferralApi(referralId: number | string) {
  return request<{ referralId: string; status: string; grantId?: string; grantNo?: string; leadId?: string }>({
    method: 'POST',
    url: `/parent/screen/referrals/${encodeURIComponent(String(referralId))}/confirm`,
  });
}

export function rejectScreenReferralApi(referralId: number | string, data: { reason?: string }) {
  return request<ParentScreenReferral>({
    method: 'POST',
    url: `/parent/screen/referrals/${encodeURIComponent(String(referralId))}/reject`,
    data,
  });
}
