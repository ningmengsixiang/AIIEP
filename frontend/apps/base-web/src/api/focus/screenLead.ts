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

export interface FocusScreenLead {
  childName?: string;
  closedReason?: string;
  closedReasonLabel?: string;
  convertedChildId?: number | string;
  createdAt?: string;
  dataSource?: string;
  id: number | string;
  lastFollowAt?: string;
  leadNo?: string;
  ownerName?: string;
  ownerUserId?: number | string;
  phoneMask?: string;
  resultLabel?: string;
  resultLevel?: string;
  screenId?: number | string;
  source?: string;
  sourceLabel?: string;
  status?: string;
  statusLabel?: string;
  updatedAt?: string;
}

export interface FocusScreenLeadFollow {
  createdAt?: string;
  fromStatus?: string;
  fromStatusLabel?: string;
  id: number | string;
  note?: string;
  operatorId?: number | string;
  operatorName?: string;
  toStatus?: string;
  toStatusLabel?: string;
}

export interface FocusScreenLeadDim {
  code?: string;
  name?: string;
  score?: number;
}

export interface FocusScreenLeadSourceSummary {
  childNameMask?: string;
  dimScores?: FocusScreenLeadDim[];
  finishedAt?: string;
  grantExpireAt?: string;
  grantNo?: string;
  nextSteps?: string;
  resultLabel?: string;
  resultLevel?: string;
  scopesJson?: string;
  screenId?: number | string;
  screenNo?: string;
  statement?: string;
  status?: string;
}

export interface FocusScreenLeadDetail extends FocusScreenLead {
  canAssign?: boolean;
  canClose?: boolean;
  canConvert?: boolean;
  canMove?: boolean;
  canReopen?: boolean;
  follows?: FocusScreenLeadFollow[];
  sourceSummary?: FocusScreenLeadSourceSummary | null;
  sourceSummaryAvailable?: boolean;
}

export interface FocusScreenLeadStats {
  arrived?: number;
  assessed?: number;
  booked?: number;
  byStatus?: Record<string, number>;
  closed?: number;
  pending?: number;
  total?: number;
}

export interface FocusScreenLeadOwner {
  nickName?: string;
  userId: number | string;
  userName?: string;
}

export async function getFocusScreenLeadListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const range = formValues?.dateRange || [];
  const res = await requestClient.get<PlusListResult<FocusScreenLead>>(
    '/focus/screen/lead/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        status: formValues?.status || undefined,
        source: formValues?.source || undefined,
        ownerUserId: formValues?.ownerUserId || undefined,
        keyword: formValues?.keyword || undefined,
        beginDate: range[0] || undefined,
        endDate: range[1] || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusScreenLeadStatsApi() {
  const res = await requestClient.get<{ data: FocusScreenLeadStats }>(
    '/focus/screen/lead/stats',
  );
  return res.data;
}

export async function getFocusScreenLeadOwnersApi() {
  const res = await requestClient.get<{ data: FocusScreenLeadOwner[] }>(
    '/focus/screen/lead/owners',
  );
  return res.data ?? [];
}

export async function getFocusScreenLeadDetailApi(id: number | string) {
  const res = await requestClient.get<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}`,
  );
  return res.data;
}

export async function assignFocusScreenLeadApi(
  id: number | string,
  data: { note?: string; ownerUserId: number | string },
) {
  const res = await requestClient.post<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}/assign`,
    data,
  );
  return res.data;
}

export async function moveFocusScreenLeadApi(
  id: number | string,
  data: { note: string; toStatus: string },
) {
  const res = await requestClient.post<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}/move`,
    data,
  );
  return res.data;
}

export async function convertFocusScreenLeadApi(
  id: number | string,
  data: { childId: number | string; note?: string },
) {
  const res = await requestClient.post<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}/convert`,
    data,
  );
  return res.data;
}

export async function closeFocusScreenLeadApi(
  id: number | string,
  data: { closedReason: string; note: string },
) {
  const res = await requestClient.post<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}/close`,
    data,
  );
  return res.data;
}

export async function reopenFocusScreenLeadApi(
  id: number | string,
  data: { note?: string },
) {
  const res = await requestClient.post<{ data: FocusScreenLeadDetail }>(
    `/focus/screen/lead/${id}/reopen`,
    data,
  );
  return res.data;
}
