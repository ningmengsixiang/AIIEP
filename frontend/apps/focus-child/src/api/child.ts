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
  assessDate: string;
  assessType: string;
  childId: number | string;
  childName: string;
  id: number | string;
  minutes: number;
  status: string;
  taskType: string;
  title: string;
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
