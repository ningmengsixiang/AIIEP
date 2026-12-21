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

/** 转介与安置记录（focus_referral） */
export interface FocusReferralRecord {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  direction?: string;
  fromOrg?: string;
  grantId?: number | string;
  grantNo?: string;
  id: number | string;
  materialsJson?: string;
  placementType?: string;
  reason?: string;
  referralNo?: string;
  referralTime?: string;
  status?: string;
  toOrg?: string;
  updateTime?: string;
}

/** 登记 / 修改转介入参（focus_referral） */
export interface FocusReferralForm {
  childId: number | string;
  direction: string;
  fromOrg?: string;
  id?: number | string;
  materialsJson?: string;
  placementType?: string;
  reason?: string;
  referralTime?: string;
  toOrg?: string;
}

/** 完成转介入参：转出可带 createGrant=true 同步创建跨机构授权 */
export interface FocusReferralCompleteForm {
  createGrant?: boolean;
  days?: number;
  grantReason?: string;
  scopes?: number;
  toTenantId?: string;
}

/** 转介分页列表 GET /focus/referral/list（按数据范围过滤） */
export async function getFocusReferralListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusReferralRecord>>(
    '/focus/referral/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        direction: formValues?.direction || undefined,
        placementType: formValues?.placementType || undefined,
        referralNo: formValues?.referralNo || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 登记转介 POST /focus/referral */
export async function addFocusReferralApi(data: FocusReferralForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/referral',
    data,
  );
  return res.data;
}

/** 修改转介 PUT /focus/referral（仅已登记状态） */
export async function updateFocusReferralApi(data: FocusReferralForm) {
  return requestClient.put('/focus/referral', data);
}

/** 完成转介 POST /focus/referral/{id}/complete（返回同步创建的授权ID，可为空） */
export async function completeFocusReferralApi(
  id: number | string,
  data?: FocusReferralCompleteForm,
) {
  const res = await requestClient.post<{ data?: null | number | string }>(
    `/focus/referral/${id}/complete`,
    data ?? {},
  );
  return res.data ?? null;
}

/** 取消转介 POST /focus/referral/{id}/cancel（必填取消原因） */
export async function cancelFocusReferralApi(
  id: number | string,
  reason: string,
) {
  return requestClient.post(`/focus/referral/${id}/cancel`, { reason });
}
