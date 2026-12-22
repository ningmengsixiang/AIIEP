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

/** 家庭任务打卡记录（focus_home_task_checkin，F17.2 / T32） */
export interface FocusHomeTaskCheckin {
  auditRemark?: string;
  completion?: string;
  completionLabel?: string;
  contentText?: string;
  id: number | string;
  imageIds?: string[];
  isLate?: boolean;
  lateFlag?: boolean;
  mediaDurationSec?: number;
  mediaIds?: string[];
  videoIds?: string[];
  checkinAt?: string;
  createTime?: string;
}

/** 家庭任务点评 / 留言（focus_home_task_comment） */
export interface FocusHomeTaskComment {
  authorId?: number | string;
  authorName?: string;
  authorType?: string;
  content?: string;
  createTime?: string;
  id: number | string;
  voiceFileId?: string;
}

/** 督导预约（focus_supervision_appointment，F17.4） */
export interface FocusSupervision {
  cancelReason?: string;
  childId?: number | string;
  childNameMask?: string;
  confirmTime?: string;
  createTime?: string;
  finishedTime?: string;
  id: number | string;
  note?: string;
  preferSlots?: string[];
  questionDesc?: string;
  status?: string;
  statusLabel?: string;
  therapistId?: number | string;
  therapistName?: string;
  updateTime?: string;
  way?: string;
  wayLabel?: string;
}

/** 家庭任务 VO（GET /focus/family/task/{id}） */
export interface FocusHomeTask {
  appointments?: FocusSupervision[];
  batchId?: string;
  bound?: boolean;
  canCheckin?: boolean;
  canClose?: boolean;
  canComment?: boolean;
  canEdit?: boolean;
  checkinAt?: string;
  checkinCount?: number;
  checkinRequire?: string;
  checkins?: FocusHomeTaskCheckin[];
  childId?: number | string;
  childName?: string;
  childNameMask?: string;
  childNo?: string;
  commentCount?: number;
  commented?: boolean;
  comments?: FocusHomeTaskComment[];
  completion?: string;
  completionLabel?: string;
  consentHomeTask?: boolean;
  consentSupervision?: boolean;
  createTime?: string;
  dataSource?: string;
  dataSourceLabel?: string;
  deadline?: string;
  description?: string;
  dueDate?: string;
  frequency?: string;
  goalDesc?: string;
  goalId?: number | string;
  goalNo?: string;
  hasCheckin?: boolean;
  id: number | string;
  iepPlanId?: number | string;
  imageIds?: string[];
  isLate?: boolean;
  issuerId?: number | string;
  issuerName?: string;
  lateDeadline?: string;
  lateFlag?: boolean;
  lateWindow?: boolean;
  mediaIds?: string[];
  planNo?: string;
  sourceLabel?: string;
  sourceType?: string;
  status?: string;
  statusLabel?: string;
  suggestDurationMin?: number;
  taskNo?: string;
  templateId?: number | string;
  title?: string;
  updateTime?: string;
  videoIds?: string[];
}

/** 下发家庭任务入参（POST /focus/family/task） */
export interface FocusHomeTaskIssueForm {
  batchId?: string;
  checkinRequire?: string;
  childId: number | string;
  description?: string;
  dueDate: string;
  frequency?: string;
  goalId: number | string;
  mediaIds?: string[];
  suggestDurationMin?: number;
  templateId?: number | string;
  title: string;
}

/** 批量下发单条（与单条下发同结构，逐条带完整任务模板字段） */
export type FocusHomeTaskBatchItem = Partial<FocusHomeTaskIssueForm> & {
  childId: number | string;
  goalId: number | string;
  title: string;
};

/** 已上传媒体 */
export interface FocusHomeTaskMedia {
  fileId: string;
  mediaType?: string;
  originalName?: string;
  size?: number;
  url?: string;
}

/** 家庭任务分页列表 GET /focus/family/task/list */
export async function getFocusHomeTaskListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const [from, to] = formValues?.dateRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusHomeTask>>(
    '/focus/family/task/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        status: formValues?.status || undefined,
        sourceType: formValues?.sourceType || undefined,
        keyword: formValues?.keyword || undefined,
        dueDateFrom: from || undefined,
        dueDateTo: to || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 家庭任务详情 GET /focus/family/task/{id} */
export async function getFocusHomeTaskDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusHomeTask }>(
    `/focus/family/task/${id}`,
  );
  if (!res.data) {
    throw new Error('家庭任务不存在');
  }
  return res.data;
}

/** 下发家庭任务 POST /focus/family/task */
export async function issueFocusHomeTaskApi(data: FocusHomeTaskIssueForm) {
  const res = await requestClient.post<{ data?: FocusHomeTask }>(
    '/focus/family/task',
    data,
  );
  return res.data;
}

/** 批量下发家庭任务 POST /focus/family/task/batch */
export async function issueBatchFocusHomeTaskApi(data: {
  items: FocusHomeTaskBatchItem[];
  templateId?: number | string;
}) {
  const res = await requestClient.post<{ data?: FocusHomeTask[] }>(
    '/focus/family/task/batch',
    data,
  );
  return res.data ?? [];
}

/** 修改家庭任务（仅待打卡） PUT /focus/family/task/{id} */
export async function updateFocusHomeTaskApi(
  id: number | string,
  data: Partial<FocusHomeTaskIssueForm>,
) {
  const res = await requestClient.put<{ data?: FocusHomeTask }>(
    `/focus/family/task/${id}`,
    data,
  );
  return res.data;
}

/** 关闭家庭任务 POST /focus/family/task/{id}/close */
export async function closeFocusHomeTaskApi(
  id: number | string,
  data: { reason: string },
) {
  return requestClient.post(`/focus/family/task/${id}/close`, data);
}

/** 治疗师点评 POST /focus/family/task/{id}/comment */
export async function commentFocusHomeTaskApi(
  id: number | string,
  data: { checkinId?: number | string; content?: string; voiceFileId?: string },
) {
  return requestClient.post(`/focus/family/task/${id}/comment`, data);
}

/** 确认督导预约 POST /focus/family/task/{id}/supervision/confirm */
export async function confirmSupervisionApi(
  taskId: number | string,
  data: {
    appointmentId?: number | string;
    confirmTime: string;
    therapistId?: number | string;
    way: string;
  },
) {
  return requestClient.post(
    `/focus/family/task/${taskId}/supervision/confirm`,
    data,
  );
}

/** 完成督导预约 POST /focus/family/task/{id}/supervision/finish */
export async function finishSupervisionApi(
  taskId: number | string,
  data: { appointmentId?: number | string; note?: string },
) {
  return requestClient.post(
    `/focus/family/task/${taskId}/supervision/finish`,
    data,
  );
}

/** 取消督导预约 POST /focus/family/task/{id}/supervision/cancel */
export async function cancelSupervisionApi(
  taskId: number | string,
  data: { appointmentId?: number | string; reason: string },
) {
  return requestClient.post(
    `/focus/family/task/${taskId}/supervision/cancel`,
    data,
  );
}

/** 上传家庭任务示范 / 打卡媒体 POST /focus/family/task/media/upload */
export async function uploadHomeTaskMediaApi(file: File, kind?: string) {
  const res = await requestClient.upload<{
    code?: number;
    data?: FocusHomeTaskMedia;
    msg?: string;
  }>('/focus/family/task/media/upload', {
    file,
    kind: kind || undefined,
  });
  if (!res?.data?.fileId) {
    throw new Error(res?.msg || '上传失败');
  }
  return res.data;
}

/** 媒体访问地址（本地存储 /api/media/{fileId}） */
export function homeTaskMediaUrl(fileId?: string) {
  return fileId ? `/api/media/${fileId}` : '';
}