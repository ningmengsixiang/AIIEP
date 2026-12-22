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

export interface FocusShareGrantRecord {
  canConfirm?: boolean;
  canRenew?: boolean;
  canRevoke?: boolean;
  childId?: number | string;
  childName?: string;
  createTime?: string;
  direction?: 'in' | 'out' | 'platform' | string;
  expireAt?: string;
  fromTenantId?: string;
  fromTenantName?: string;
  globalId?: number | string;
  grantNo?: string;
  id: number | string;
  lastRenewAt?: string;
  purpose?: string;
  receiverConfirmedAt?: string;
  receiverConfirmedBy?: number | string;
  renewCount?: number;
  revokeReason?: string;
  revokedBy?: number | string;
  scopes?: string[];
  scopesJson?: string;
  shareDays?: number;
  sourceReferralId?: number | string;
  startTime?: string;
  status?: string;
  toTenantId?: string;
  toTenantName?: string;
}

export interface FocusDataAccessLogRecord {
  accessDesc?: string;
  accessTime?: string;
  childId?: number | string;
  grantId?: number | string;
  id: number | string;
  scopeKey?: string;
  toTenantId?: string;
  userId?: number | string;
  userName?: string;
}

export interface FocusEvalReferenceRecord {
  createTime?: string;
  grantId?: number | string;
  id: number | string;
  isReassessment?: string;
  newAssessmentId?: number | string;
  newAssessmentNo?: string;
  purpose?: string;
  refNo?: string;
  referencedAt?: string;
  referencedBy?: number | string;
  sourceAssessmentId?: number | string;
  sourceAssessmentNo?: string;
  sourceDate?: string;
  sourceScoresJson?: string;
  sourceTenantId?: string;
  sourceTenantName?: string;
  status?: string;
  toTenantId?: string;
  toTenantName?: string;
}

export interface FocusShareGrantDetail extends FocusShareGrantRecord {
  accessLogs?: FocusDataAccessLogRecord[];
  evalRefs?: FocusEvalReferenceRecord[];
}

/** 共享授权列表 GET /focus/share/grant/list */
export async function getFocusShareGrantListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusShareGrantRecord>>(
    '/focus/share/grant/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        grantNo: formValues?.grantNo || undefined,
        direction: formValues?.direction || undefined,
        status: formValues?.status || undefined,
        expiring: formValues?.expiring || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 共享授权详情 GET /focus/share/grant/{id} */
export async function getFocusShareGrantDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusShareGrantDetail }>(
    `/focus/share/grant/${id}`,
  );
  return res.data;
}

/** 接收机构确认接收 POST /focus/share/grant/{id}/confirm-receive */
export async function confirmFocusShareGrantApi(
  id: number | string,
  body: { reason?: string } = {},
) {
  const res = await requestClient.post<{ data: FocusShareGrantRecord }>(
    `/focus/share/grant/${id}/confirm-receive`,
    body,
  );
  return res.data;
}

/** 授权方续期 POST /focus/share/grant/{id}/renew */
export async function renewFocusShareGrantApi(
  id: number | string,
  body: { additionalDays: number; reason?: string },
) {
  const res = await requestClient.post<{ data: FocusShareGrantRecord }>(
    `/focus/share/grant/${id}/renew`,
    body,
  );
  return res.data;
}

/** 授权方撤回 POST /focus/share/grant/{id}/revoke */
export async function revokeFocusShareGrantApi(
  id: number | string,
  body: { reason: string },
) {
  const res = await requestClient.post<{ data: FocusShareGrantRecord }>(
    `/focus/share/grant/${id}/revoke`,
    body,
  );
  return res.data;
}

/** 访问日志 GET /focus/share/grant/{id}/access-log */
export async function getFocusShareGrantAccessLogsApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusDataAccessLogRecord[] }>(
    `/focus/share/grant/${id}/access-log`,
  );
  return res.data ?? [];
}

/** 评估复用列表 GET /focus/eval/ref/list */
export async function getFocusEvalRefListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusEvalReferenceRecord>>(
    '/focus/eval/ref/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        refNo: formValues?.refNo || undefined,
        status: formValues?.status || undefined,
        isReassessment: formValues?.isReassessment || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 新增评估复用引用 POST /focus/eval/ref */
export async function createFocusEvalRefApi(data: {
  grantId: number | string;
  purpose?: string;
  sourceAssessmentId: number | string;
}) {
  const res = await requestClient.post<{ data: FocusEvalReferenceRecord }>(
    '/focus/eval/ref',
    data,
  );
  return res.data;
}

/** 基于复用快照发起复评 POST /focus/eval/ref/{id}/reassessment */
export async function reassessFocusEvalRefApi(
  id: number | string,
  body: { purpose?: string } = {},
) {
  const res = await requestClient.post<{ data: FocusEvalReferenceRecord }>(
    `/focus/eval/ref/${id}/reassessment`,
    body,
  );
  return res.data;
}
