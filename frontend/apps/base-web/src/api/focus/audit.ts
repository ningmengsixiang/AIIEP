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

/** 审计日志（focus_audit_log，只写表；此处为审计页只读视图） */
export interface FocusAuditLog {
  action?: string;
  afterJson?: string;
  beforeJson?: string;
  errorMsg?: string;
  id: number | string;
  ip?: string;
  module?: string;
  objId?: string;
  objName?: string;
  objType?: string;
  opTime?: string;
  result?: string;
  roleName?: string;
  tenantId?: string;
  userId?: number;
  userName?: string;
}

/** 审计日志分页查询 GET /focus/audit/list（查询本身会写一条 audit_query 审计） */
export async function getFocusAuditListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const [beginTime, endTime] = formValues?.opTimeRange ?? [];
  const res = await requestClient.get<PlusListResult<FocusAuditLog>>(
    '/focus/audit/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        module: formValues?.module || undefined,
        action: formValues?.action || undefined,
        objType: formValues?.objType || undefined,
        objId: formValues?.objId || undefined,
        objName: formValues?.objName || undefined,
        userName: formValues?.userName || undefined,
        result: formValues?.result || undefined,
        beginTime: beginTime || undefined,
        endTime: endTime || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 审计日志详情 GET /focus/audit/{id}（含前后 JSON 摘要） */
export async function getFocusAuditDetailApi(id: number | string) {
  const res = await requestClient.get<{ data?: FocusAuditLog }>(
    `/focus/audit/${id}`,
  );
  return res.data;
}
