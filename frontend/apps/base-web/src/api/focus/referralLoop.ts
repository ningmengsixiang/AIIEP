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

export interface FocusReferralLoopRecord {
  acceptedAt?: string;
  acceptedBy?: number | string;
  childId?: number | string;
  childName?: string;
  closeReason?: string;
  closeType?: string;
  createTime?: string;
  direction?: 'in' | 'out' | string;
  expireAt?: string;
  finishedAt?: string;
  fromTenantId?: string;
  fromTenantName?: string;
  globalId?: number | string;
  grantId?: number | string;
  id: number | string;
  parentConfirmedAt?: string;
  parentGuardianId?: number | string;
  parentReferralId?: number | string;
  purpose?: string;
  referralNo?: string;
  rejectReason?: string;
  remindAt?: string;
  remindSentAt?: string;
  serviceStartedAt?: string;
  shareDays?: number;
  shareScope?: string;
  sourceReferralId?: number | string;
  sourceScreenId?: number | string;
  sourceType?: string;
  status?: string;
  toTenantId?: string;
  toTenantName?: string;
  updateTime?: string;
}

export interface FocusReferralEvent {
  action?: string;
  createTime?: string;
  id: number | string;
  note?: string;
  operatorId?: number | string;
  operatorName?: string;
  referralId?: number | string;
}

export interface FocusReferralLoopDetail extends FocusReferralLoopRecord {
  events?: FocusReferralEvent[];
}

export interface FocusReferralLoopCreateForm {
  childId: number | string;
  purpose: string;
  shareDays: number;
  shareScope: string;
  sourceReferralId?: number | string;
  sourceScreenId?: number | string;
  sourceType: string;
  toTenantId: string;
}

export interface FocusReferralLoopCreateResult {
  action?: string;
  expireAt?: string;
  grantId?: number | string;
  id: number | string;
  newReferralId?: number | string;
  newReferralNo?: string;
  referralNo?: string;
  remindAt?: string;
  status?: string;
}

/** 转介列表 GET /focus/referral/loop/list */
export async function getFocusReferralLoopListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusReferralLoopRecord>>(
    '/focus/referral/loop/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        referralNo: formValues?.referralNo || undefined,
        direction: formValues?.direction || undefined,
        status: formValues?.status || undefined,
        sourceType: formValues?.sourceType || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 转介详情 GET /focus/referral/loop/{id} */
export async function getFocusReferralLoopDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusReferralLoopDetail }>(
    `/focus/referral/loop/${id}`,
  );
  return res.data;
}

/** 新建转介草稿 POST /focus/referral/loop */
export async function createFocusReferralLoopApi(
  data: FocusReferralLoopCreateForm,
) {
  const res = await requestClient.post<{ data: FocusReferralLoopCreateResult }>(
    '/focus/referral/loop',
    data,
  );
  return res.data;
}

/** 转介状态动作 POST /focus/referral/loop/{id}/{action} */
export async function actionFocusReferralLoopApi(
  id: number | string,
  action: string,
  body: { closeType?: string; reason?: string } = {},
) {
  const res = await requestClient.post<{ data: FocusReferralLoopCreateResult }>(
    `/focus/referral/loop/${id}/${action}`,
    body,
  );
  return res.data;
}
