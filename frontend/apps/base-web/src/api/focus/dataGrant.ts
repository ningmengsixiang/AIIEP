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

/** 跨机构只读授权（focus_data_grant，无 tenant_id，按 from/to_tenant_id 区分双方） */
export interface FocusDataGrantRecord {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  expireTime?: string;
  fromTenantId?: string;
  fromTenantName?: string;
  grantNo?: string;
  id: number | string;
  reason?: string;
  revokeReason?: string;
  revokeTime?: string;
  scopeBits?: number[];
  scopeLabels?: string[];
  scopes?: number;
  startTime?: string;
  status?: string;
  toTenantId?: string;
  toTenantName?: string;
}

/** 创建跨机构授权入参（scopes 位掩码：1 档案摘要 / 2 评估 / 4 计划 / 8 报告；days 1–30） */
export interface FocusDataGrantCreateForm {
  childId: number | string;
  days: number;
  reason?: string;
  scopes: number;
  toTenantId: string;
}

/** 跨租户只读返回（GET /focus/data-grant/read/{childId}?scope=） */
export interface FocusGrantRead {
  assessments?: Record<string, any>[];
  childId?: number | string;
  childName?: string;
  expireTime?: string;
  fromTenantId?: string;
  fromTenantName?: string;
  grantNo?: string;
  plans?: Record<string, any>[];
  readAt?: string;
  reports?: Record<string, any>[];
  scope?: number;
  scopeLabel?: string;
  summary?: null | Record<string, any>;
}

/** 授权方：本机构发出的授权列表 GET /focus/data-grant/list */
export async function getFocusDataGrantSentListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusDataGrantRecord>>(
    '/focus/data-grant/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        grantNo: formValues?.grantNo || undefined,
        status: formValues?.status || undefined,
        toTenantId: formValues?.toTenantId || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 接收方：本机构收到的有效授权列表 GET /focus/data-grant/received */
export async function getFocusDataGrantReceivedListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusDataGrantRecord>>(
    '/focus/data-grant/received',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        fromTenantId: formValues?.fromTenantId || undefined,
        grantNo: formValues?.grantNo || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 创建授权 POST /focus/data-grant（仅机构管理员；须监护人已同意「向转介机构共享」） */
export async function createFocusDataGrantApi(data: FocusDataGrantCreateForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/data-grant',
    data,
  );
  return res.data;
}

/** 撤销授权 POST /focus/data-grant/{id}/revoke（立即生效，必填撤销原因） */
export async function revokeFocusDataGrantApi(
  id: number | string,
  reason: string,
) {
  return requestClient.post(`/focus/data-grant/${id}/revoke`, { reason });
}

/** 跨租户只读 GET /focus/data-grant/read/{childId}?scope=（每次读取写 read_cross 审计） */
export async function readFocusDataGrantApi(
  childId: number | string,
  scope: number,
) {
  const res = await requestClient.get<{ data?: FocusGrantRead }>(
    `/focus/data-grant/read/${childId}`,
    { params: { scope } },
  );
  return res.data ?? null;
}
