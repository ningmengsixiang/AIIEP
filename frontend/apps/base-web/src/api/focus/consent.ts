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

/** 单项撤回记录（scope_withdraw_json 数组元素） */
export interface FocusConsentScopeWithdraw {
  reason?: string;
  scopeBit: number;
  scopeLabel?: string;
  time?: string;
}

/** 知情同意记录（focus_consent_record） */
export interface FocusConsentRecord {
  attachmentId?: number | string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  consentNo?: string;
  consentType?: string;
  createTime?: string;
  daysLeft?: number;
  expiringSoon?: boolean;
  expireDate?: string;
  id: number | string;
  remark?: string;
  scope?: number;
  scopeBits?: number[];
  scopeLabels?: string[];
  scopeWithdrawJson?: string;
  scopeWithdraws?: FocusConsentScopeWithdraw[];
  signTime?: string;
  signType?: string;
  signerName?: string;
  signerRelation?: string;
  status?: string;
  versionNo?: string;
  withdrawReason?: string;
  withdrawTime?: string;
}

/** 当前有效同意（GET /focus/consent/valid/{childId}、/check） */
export interface FocusConsentValid {
  attachmentId?: number | string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  consentNo?: string;
  consentType?: string;
  daysLeft?: number;
  expiringSoon?: boolean;
  expireDate?: string;
  id: number | string;
  scope?: number;
  scopeBits?: number[];
  scopeLabels?: string[];
  scopeWithdrawJson?: string;
  scopeWithdraws?: FocusConsentScopeWithdraw[];
  signTime?: string;
  signType?: string;
  signerName?: string;
  signerRelation?: string;
  status?: string;
  versionNo?: string;
}

/** 签署知情同意入参（scope 为位掩码：1–512 共 10 类同意项，见 focus_consent_scope 字典） */
export interface FocusConsentSignForm {
  attachmentId?: number | string;
  childId: number | string;
  consentType?: string;
  expireDate: string;
  remark?: string;
  scope: number;
  signerName: string;
  signerRelation?: string;
  signTime?: string;
  signType?: string;
  versionNo?: string;
}

/** 同意记录分页列表 GET /focus/consent/list */
export async function getFocusConsentListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusConsentRecord>>(
    '/focus/consent/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        childName: formValues?.childName || undefined,
        consentNo: formValues?.consentNo || undefined,
        consentType: formValues?.consentType || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 签署知情同意 POST /focus/consent（旧有效记录自动置为「已变更」） */
export async function signFocusConsentApi(data: FocusConsentSignForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/consent',
    data,
  );
  return res.data;
}

/**
 * 撤回知情同意 POST /focus/consent/{id}/withdraw（立即生效，需填写原因）
 * scopeBit 为空 → 整条撤回；传 scopeBit → 仅撤回该项并触发对应停采/停用/删视频/停任务联动
 */
export async function withdrawFocusConsentApi(
  id: number | string,
  reason: string,
  scopeBit?: number,
) {
  return requestClient.post(`/focus/consent/${id}/withdraw`, {
    reason,
    ...(scopeBit ? { scopeBit } : {}),
  });
}

/** 当前有效同意 GET /focus/consent/valid/{childId}（无有效同意返回 null） */
export async function getFocusConsentValidApi(childId: number | string) {
  const res = await requestClient.get<{ data?: FocusConsentValid | null }>(
    `/focus/consent/valid/${childId}`,
  );
  return res.data ?? null;
}

/** 采集前置校验 GET /focus/consent/check（40301 无有效同意 / 40302 未勾选对应范围位） */
export async function checkFocusConsentApi(
  childId: number | string,
  scope?: number,
) {
  const res = await requestClient.get<{ data?: FocusConsentValid | null }>(
    '/focus/consent/check',
    { params: { childId, scope: scope ?? undefined } },
  );
  return res.data ?? null;
}
