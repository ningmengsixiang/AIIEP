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

/** 观察记录（focus_observation，F7.2 / T20） */
export interface FocusObservation {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  content?: string;
  createTime?: string;
  dataSource?: string;
  editable?: boolean;
  id: number | string;
  obsTime?: string;
  recorderId?: number | string;
  recorderName?: string;
  remark?: string;
  scene?: string;
  sessionId?: string;
  sessionStartTime?: string;
  sessionStatus?: string;
  tags?: string[];
  updateTime?: string;
}

/** 观察记录新增 / 修改入参 */
export interface FocusObservationForm {
  childId: number | string;
  content: string;
  dataSource?: string;
  obsTime: string;
  remark?: string;
  scene: string;
  sessionId?: string;
  tags: string[];
}

/** 观察记录分页列表 */
export async function getFocusObservationListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const [from, to] = formValues?.dateRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusObservation>>(
    '/focus/observation/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        scene: formValues?.scene || undefined,
        tag: formValues?.tag || undefined,
        keyword: formValues?.keyword || undefined,
        from: from || undefined,
        to: to || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 观察记录详情 */
export async function getFocusObservationDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusObservation }>(
    `/focus/observation/${id}`,
  );
  return res.data;
}

/** 新增观察记录 */
export async function addFocusObservationApi(data: FocusObservationForm) {
  const res = await requestClient.post<{ data?: FocusObservation }>(
    '/focus/observation',
    data,
  );
  return res.data;
}

/** 修改观察记录（仅本人 24 小时内） */
export async function updateFocusObservationApi(
  id: number | string,
  data: FocusObservationForm,
) {
  const res = await requestClient.put<{ data?: FocusObservation }>(
    `/focus/observation/${id}`,
    data,
  );
  return res.data;
}

/** 软删观察记录（必须填写删除原因） */
export async function removeFocusObservationApi(
  id: number | string,
  reason: string,
) {
  return requestClient.delete(`/focus/observation/${id}`, {
    params: { reason },
  });
}
