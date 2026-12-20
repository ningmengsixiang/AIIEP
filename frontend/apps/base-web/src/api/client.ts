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

export interface SysClient {
  activeTimeout?: number;
  clientId?: string;
  clientKey?: string;
  clientSecret?: string;
  createTime?: string;
  deviceType?: string;
  grantType?: string;
  grantTypeList?: string[];
  id: number;
  status?: string;
  timeout?: number;
}

/** 客户端列表 GET /system/client/list */
export async function getClientListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysClient>>(
    '/system/client/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        clientKey: formValues?.clientKey || undefined,
        clientSecret: formValues?.clientSecret || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getClientDetailApi(id: number) {
  const res = await requestClient.get<{ data?: SysClient }>(
    `/system/client/${id}`,
  );
  return res.data;
}

export function addClientApi(data: Record<string, any>) {
  return requestClient.post('/system/client', data);
}

export function updateClientApi(data: Record<string, any>) {
  return requestClient.put('/system/client', data);
}

export function changeClientStatusApi(clientId: string, status: string) {
  return requestClient.put('/system/client/changeStatus', { clientId, status });
}

export function deleteClientApi(ids: number | string) {
  return requestClient.delete(`/system/client/${ids}`);
}
