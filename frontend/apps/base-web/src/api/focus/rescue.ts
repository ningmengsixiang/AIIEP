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

export interface FocusRescueRecord {
  agreementEnd?: string;
  agreementNo?: string;
  agreementStart?: string;
  applyNo?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  daysToExpiry?: number;
  disabilityLevel?: string;
  disabilityType?: string;
  endDate?: string;
  expiring?: boolean;
  expiryState?: string;
  filingNo?: string;
  id: number | string;
  remark?: string;
  rescueNo?: string;
  rescueType?: string;
  rescueTypeLabel?: string;
  standardId?: number | string;
  startDate?: string;
  status?: string;
  statusLabel?: string;
  updateTime?: string;
}

export interface FocusServiceLog {
  childId?: number | string;
  childName?: string;
  childNo?: string;
  confirmTime?: string;
  createTime?: string;
  durationMin?: number;
  guardianConfirmed?: string;
  id: number | string;
  implementerId?: number | string;
  implementerName?: string;
  remark?: string;
  rescueId?: number | string;
  rescueNo?: string;
  serviceDate?: string;
  serviceItem?: string;
}

export interface FocusServiceSummary {
  confirmedCount?: number;
  period?: string;
  serviceCount?: number;
  totalMinutes?: number;
  unconfirmedCount?: number;
}

export interface FocusSettlement {
  amount?: number | string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  confirmTime?: string;
  createTime?: string;
  id: number | string;
  period?: string;
  remark?: string;
  rescueId?: number | string;
  rescueNo?: string;
  serviceCount?: number;
  settlementNo?: string;
  status?: string;
  statusLabel?: string;
  totalMinutes?: number;
  unconfirmedCount?: number;
}

export async function getFocusRescueListApi(
  page: PageQuery,
  values: Record<string, any> = {},
) {
  const res = await requestClient.get<PlusListResult<FocusRescueRecord>>(
    '/focus/rescue/record/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: values.childId || undefined,
        childName: values.childName || undefined,
        status: values.status || undefined,
        rescueType: values.rescueType || undefined,
        rescueNo: values.rescueNo || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusRescueDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusRescueRecord }>(
    `/focus/rescue/record/${id}`,
  );
  return res.data;
}

export async function addFocusRescueApi(data: Record<string, any>) {
  return requestClient.post('/focus/rescue/record', data);
}

export async function updateFocusRescueApi(data: Record<string, any>) {
  return requestClient.put('/focus/rescue/record', data);
}

export async function auditFocusRescueApi(
  id: number | string,
  data: { comment?: string; filingNo?: string; pass: boolean },
) {
  const res = await requestClient.post<{ data?: FocusRescueRecord }>(
    `/focus/rescue/record/${id}/audit`,
    data,
  );
  return res.data;
}

export async function getFocusServiceLogListApi(
  page: PageQuery,
  values: Record<string, any> = {},
) {
  const [from, to] = values.dateRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusServiceLog>>(
    '/focus/rescue/service-log/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        rescueId: values.rescueId || undefined,
        childId: values.childId || undefined,
        childName: values.childName || undefined,
        serviceItem: values.serviceItem || undefined,
        guardianConfirmed: values.guardianConfirmed || undefined,
        from: from || undefined,
        to: to || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getFocusServiceLogSummaryApi(
  rescueId: number | string,
  period?: string,
) {
  const res = await requestClient.get<{ data?: FocusServiceSummary }>(
    '/focus/rescue/service-log/summary',
    { params: { period, rescueId } },
  );
  return res.data;
}

export async function addFocusServiceLogApi(data: Record<string, any>) {
  return requestClient.post('/focus/rescue/service-log', data);
}

export async function updateFocusServiceLogApi(data: Record<string, any>) {
  return requestClient.put('/focus/rescue/service-log', data);
}

export async function confirmFocusServiceLogApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusServiceLog }>(
    `/focus/rescue/service-log/${id}/confirm`,
  );
  return res.data;
}

export async function getFocusSettlementListApi(
  page: PageQuery,
  values: Record<string, any> = {},
) {
  const res = await requestClient.get<PlusListResult<FocusSettlement>>(
    '/focus/rescue/settlement/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        rescueId: values.rescueId || undefined,
        childId: values.childId || undefined,
        childName: values.childName || undefined,
        rescueNo: values.rescueNo || undefined,
        period: values.period || undefined,
        status: values.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function generateFocusSettlementApi(data: Record<string, any>) {
  return requestClient.post('/focus/rescue/settlement/generate', data);
}

export async function confirmFocusSettlementApi(id: number | string) {
  const res = await requestClient.post<{ data?: FocusSettlement }>(
    `/focus/rescue/settlement/${id}/confirm`,
  );
  return res.data;
}
