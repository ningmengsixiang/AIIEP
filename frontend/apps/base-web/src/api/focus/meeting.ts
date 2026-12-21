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

/** 会议参会人（保存与展示共用） */
export interface FocusMeetingAttendee {
  attended?: boolean;
  name: string;
  role?: string;
}

/** 会议列表查询 */
export interface FocusMeetingQuery {
  childId?: number | string;
  childName?: string;
  guardianAttended?: string;
  meetingNo?: string;
  planId?: number | string;
  status?: string;
}

/** 会议列表/详情行 */
export interface FocusMeeting {
  attachmentIds?: string;
  attendees?: FocusMeetingAttendee[];
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  decision?: string;
  guardianAttended?: string;
  hostName?: string;
  hostUserId?: number | string;
  id: number | string;
  meetingNo?: string;
  meetingTime?: string;
  minutes?: string;
  place?: string;
  planId?: number | string;
  planNo?: string;
  planVersion?: number;
  status?: string;
  updateTime?: string;
}

/** 会议保存表单 */
export interface FocusMeetingSaveForm {
  attachmentIds?: string;
  attendees: FocusMeetingAttendee[];
  decision?: string;
  guardianAttended?: string;
  hostUserId?: number | string;
  id?: number | string;
  meetingTime: string;
  minutes?: string;
  place?: string;
  planId: number | string;
}

/** 会议归档表单 */
export interface FocusMeetingArchiveForm {
  decision: string;
  minutes: string;
}

/** 会议列表 GET /focus/meeting/list */
export async function getFocusMeetingListApi(
  page: PageQuery,
  formValues: FocusMeetingQuery,
) {
  const res = await requestClient.get<PlusListResult<FocusMeeting>>(
    '/focus/meeting/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        meetingNo: formValues?.meetingNo || undefined,
        planId: formValues?.planId || undefined,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        status: formValues?.status || undefined,
        guardianAttended: formValues?.guardianAttended || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 会议详情 GET /focus/meeting/{id} */
export async function getFocusMeetingDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusMeeting }>(
    `/focus/meeting/${id}`,
  );
  if (!res.data) {
    throw new Error('会议记录不存在');
  }
  return res.data;
}

/** 新建会议 POST /focus/meeting */
export async function createFocusMeetingApi(data: FocusMeetingSaveForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/meeting',
    data,
  );
  return res.data;
}

/** 编辑会议 PUT /focus/meeting */
export async function updateFocusMeetingApi(data: FocusMeetingSaveForm) {
  return requestClient.put('/focus/meeting', data);
}

/** 归档会议 POST /focus/meeting/{id}/archive */
export async function archiveFocusMeetingApi(
  id: number | string,
  data: FocusMeetingArchiveForm,
) {
  return requestClient.post(`/focus/meeting/${id}/archive`, data);
}
