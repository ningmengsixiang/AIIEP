import type { MenuTreeNode } from '#/api/system-admin';

import { baseRequestClient, requestClient } from '#/api/request';
import { encryptRequestBody } from '#/utils/crypto';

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

export interface SysTenant {
  accountCount?: number;
  address?: string;
  companyName?: string;
  contactPhone?: string;
  contactUserName?: string;
  createTime?: string;
  domain?: string;
  expireTime?: string;
  id: number;
  intro?: string;
  licenseNumber?: string;
  packageId?: number;
  packageName?: string;
  remark?: string;
  status?: string;
  tenantId: string;
}

export interface SysTenantPackage {
  createTime?: string;
  menuCheckStrictly?: boolean;
  menuIds?: string;
  packageId: number;
  packageName: string;
  remark?: string;
  status?: string;
}

/** 租户列表(仅超管) GET /system/tenant/list */
export async function getTenantListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysTenant>>(
    '/system/tenant/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        tenantId: formValues?.tenantId || undefined,
        companyName: formValues?.companyName || undefined,
        contactUserName: formValues?.contactUserName || undefined,
        contactPhone: formValues?.contactPhone || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getTenantDetailApi(id: number) {
  const res = await requestClient.get<{ data?: SysTenant }>(
    `/system/tenant/${id}`,
  );
  return res.data;
}

/** 新增租户 POST /system/tenant 带 @ApiEncrypt,请求体必须加密 */
export function addTenantApi(data: Record<string, any>) {
  const { body, encryptKey } = encryptRequestBody(data);
  return baseRequestClient.post('/system/tenant', body, {
    headers: { 'encrypt-key': encryptKey },
  });
}

export function updateTenantApi(data: Record<string, any>) {
  return requestClient.put('/system/tenant', data);
}

export function changeTenantStatusApi(id: number, status: string) {
  return requestClient.put('/system/tenant/changeStatus', { id, status });
}

export function deleteTenantApi(ids: number | string) {
  return requestClient.delete(`/system/tenant/${ids}`);
}

/** 同步租户套餐 GET /system/tenant/syncTenantPackage(参数型) */
export function syncTenantPackageApi(tenantId: string, packageId: number) {
  return requestClient.get('/system/tenant/syncTenantPackage', {
    params: { tenantId, packageId },
  });
}

export function syncTenantDictApi() {
  return requestClient.get('/system/tenant/syncTenantDict');
}

export function syncTenantConfigApi() {
  return requestClient.get('/system/tenant/syncTenantConfig');
}

/** 租户套餐列表 GET /system/tenant/package/list */
export async function getTenantPackageListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysTenantPackage>>(
    '/system/tenant/package/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        packageName: formValues?.packageName || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 套餐下拉 GET /system/tenant/package/selectList */
export async function getTenantPackageSelectListApi() {
  const res = await requestClient.get<{ data?: SysTenantPackage[] }>(
    '/system/tenant/package/selectList',
  );
  return res.data ?? [];
}

export async function getTenantPackageDetailApi(packageId: number) {
  const res = await requestClient.get<{ data?: SysTenantPackage }>(
    `/system/tenant/package/${packageId}`,
  );
  return res.data;
}

/** 租户套餐菜单权限树 GET /system/menu/tenantPackageMenuTreeselect/{packageId}(已剔除租户管理菜单) */
export async function getTenantPackageMenuTreeselectApi(packageId: number) {
  const res = await requestClient.get<{
    data?: { checkedKeys?: number[]; menus?: MenuTreeNode[] };
  }>(`/system/menu/tenantPackageMenuTreeselect/${packageId}`);
  return {
    checkedKeys: (res.data?.checkedKeys ?? []).map(Number),
    menus: res.data?.menus ?? [],
  };
}

export function addTenantPackageApi(data: Record<string, any>) {
  return requestClient.post('/system/tenant/package', data);
}

export function updateTenantPackageApi(data: Record<string, any>) {
  return requestClient.put('/system/tenant/package', data);
}

export function changeTenantPackageStatusApi(
  packageId: number,
  status: string,
) {
  return requestClient.put('/system/tenant/package/changeStatus', {
    packageId,
    status,
  });
}

export function deleteTenantPackageApi(ids: number | string) {
  return requestClient.delete(`/system/tenant/package/${ids}`);
}
