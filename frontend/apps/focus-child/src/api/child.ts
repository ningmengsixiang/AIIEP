import { request } from '#/api/request';

export interface ChildAssessDetail {
  assessDate: string;
  assessmentNo: string;
  assessType: string;
  childId: number | string;
  childName: string;
  id: number | string;
  minutes: number;
  recordedTasks: number;
  records: ChildAssessRecord[];
  status: string;
  tasks: ChildTaskItem[];
  title: string;
  totalTasks: number;
}

export interface ChildAssessItemPayload {
  promptLevel?: string;
  reactionMs?: number;
  remark?: string;
  resultLevel: string;
  rounds?: number;
  taskId: number | string;
}

export interface ChildAssessRecord {
  id: number | string;
  itemKey: string;
  itemName: string;
  promptLevel: string;
  reactionMs: null | number;
  recorderId: number | string;
  recordTime: string;
  remark: null | string;
  resultLevel: string;
  rounds: null | number;
  score: null | number | string;
  taskId: number | string;
}

export interface ChildMe {
  childEnabled: boolean;
  idleLogoutMinutes: number;
  operator: ChildOperator;
  tenantId: string;
  tenantName: string;
}

export interface ChildOperator {
  name: string;
  tenantId: string;
  userId: number | string;
}

export interface ChildTask {
  activityDesc?: string;
  assessDate?: string;
  assessType?: string;
  childId: number | string;
  childName: string;
  goalDesc?: string;
  id: number | string;
  levelCode?: string;
  levelName?: string;
  minutes: number;
  planItemId?: number | string;
  status?: string;
  taskType: string;
  title: string;
}

export interface ChildTrainDetail {
  activityDesc: null | string;
  adultCompanionNotice: string;
  adultCompanionRequired: boolean;
  assetVersion: string;
  childId: number | string;
  childName: string;
  difficulty: string;
  gameType: string;
  toolName?: null | string;
  subjectName?: null | string;
  goalDesc: null | string;
  goalId: number | string;
  levelCode: string;
  levelDimensions: string;
  levelDurationSec: number;
  levelId: number | string;
  levelName: string;
  maxMinutes: number;
  minutes: number;
  planId: number | string;
  planItemId: number | string;
  planNo: string;
  planVersion: number;
  playDesc: string;
}

export interface ChildTrainFinishPayload {
  endTime?: string;
  metrics?: Record<string, number | string>;
  remark?: string;
}

export interface ChildTrainAbortPayload {
  endTime?: string;
  reason: string;
}

export interface ChildTrainSessionVo {
  abortReason?: null | string;
  childId: number | string;
  childName?: string;
  durationExceeded?: string;
  durationSec?: number;
  endTime?: null | string;
  id: number | string;
  metrics?: Record<string, number | string>;
  offlineFlag?: string;
  planItemId: number | string;
  remark?: null | string;
  sessionId: string;
  source?: string;
  startTime: string;
  status: string;
}

export interface ChildOfflineSessionPayload {
  abortReason?: string;
  childId: number | string;
  dataSource?: string;
  deviceId?: string;
  endTime: string;
  goalId?: number | string;
  levelId?: number | string;
  metrics?: Record<string, number>;
  offlineFlag?: string;
  planItemId: number | string;
  remark?: string;
  sessionId: string;
  source?: string;
  startTime: string;
  status: '1' | '2';
}

export interface ChildSessionSyncResult {
  result: 'created' | 'duplicated' | string;
  sessionId: string;
}

export interface ChildTrainStartPayload {
  childId?: number | string;
  deviceId?: string;
  planItemId: number | string;
  sessionId: string;
  source?: '1';
}

export interface ChildTaskItem {
  dimensionCode: string;
  dimensionName: string;
  guideText: string;
  resultOptions: string;
  taskCode: string;
  taskId: number | string;
  taskName: string;
}

export interface ChildTasks {
  operator: ChildOperator;
  tasks: ChildTask[];
}

/** 当前操作人、租户与儿童端开关 */
export function getChildMeApi(): Promise<ChildMe> {
  return request<ChildMe>('/focus/child-api/me');
}

/** 待开始评估任务（仅当前操作人负责儿童） */
export function getChildTasksApi(): Promise<ChildTasks> {
  return request<ChildTasks>('/focus/child-api/tasks');
}

/** 评估任务详情（任务卡片、指导语、已有记录） */
export function getChildAssessDetailApi(
  id: number | string,
): Promise<ChildAssessDetail> {
  return request<ChildAssessDetail>(
    `/focus/child-api/assess/${encodeURIComponent(String(id))}`,
  );
}

/** 儿童端记录一项表现（固定 child:{taskId}，可覆盖重选） */
export function recordChildAssessItemApi(
  id: number | string,
  payload: ChildAssessItemPayload,
): Promise<ChildAssessRecord> {
  return request<ChildAssessRecord>(
    `/focus/child-api/assess/${encodeURIComponent(String(id))}/item`,
    { body: payload, method: 'POST' },
  );
}

/** 训练准备页详情（计划项、目标、关卡、成人陪同提示） */
export function getChildTrainDetailApi(
  planItemId: number | string,
): Promise<ChildTrainDetail> {
  return request<ChildTrainDetail>(
    `/focus/child-api/train/${encodeURIComponent(String(planItemId))}`,
  );
}

/** 开始训练场次（sessionId 幂等；儿童端来源固定 1 设备采集） */
export function startChildTrainSessionApi(
  payload: ChildTrainStartPayload,
): Promise<ChildTrainSessionVo> {
  return request<ChildTrainSessionVo>('/focus/child-api/session/start', {
    body: payload,
    method: 'POST',
  });
}

/** 完成训练场次（按业务 sessionId） */
export function finishChildTrainSessionApi(
  sessionId: string,
  payload: ChildTrainFinishPayload,
): Promise<ChildTrainSessionVo> {
  return request<ChildTrainSessionVo>(
    `/focus/child-api/session/${encodeURIComponent(sessionId)}/finish`,
    { body: payload, method: 'POST' },
  );
}

/** 中止训练场次（休息一下，保留已发生时长） */
export function abortChildTrainSessionApi(
  sessionId: string,
  payload: ChildTrainAbortPayload,
): Promise<ChildTrainSessionVo> {
  return request<ChildTrainSessionVo>(
    `/focus/child-api/session/${encodeURIComponent(sessionId)}/abort`,
    { body: payload, method: 'POST' },
  );
}

/** 离线训练场次批量补传（最多 50 条，按 sessionId 幂等） */
export function syncChildTrainSessionsApi(payload: {
  sessions: ChildOfflineSessionPayload[];
}): Promise<ChildSessionSyncResult[]> {
  return request<ChildSessionSyncResult[]>('/focus/child-api/session/sync', {
    body: payload,
    method: 'POST',
  });
}
