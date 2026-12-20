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

export interface MenuTreeNode {
  children?: MenuTreeNode[];
  id: number;
  label: string;
}

export interface SysMenu {
  children?: SysMenu[];
  component?: string;
  createTime?: string;
  icon?: string;
  isCache?: string;
  isFrame?: string;
  menuId: number;
  menuName: string;
  menuType?: string;
  orderNum?: number;
  parentId?: number;
  path?: string;
  perms?: string;
  query?: string;
  status?: string;
  visible?: string;
}

export async function getMenuListApi(params?: Record<string, any>) {
  const res = await requestClient.get<{ data?: SysMenu[] }>(
    '/system/menu/list',
    {
      params,
    },
  );
  return res.data ?? [];
}

export async function getMenuDetailApi(menuId: number) {
  const res = await requestClient.get<{ data?: SysMenu }>(
    `/system/menu/${menuId}`,
  );
  return res.data;
}

export async function getMenuTreeselectApi() {
  const res = await requestClient.get<{ data?: MenuTreeNode[] }>(
    '/system/menu/treeselect',
  );
  return res.data ?? [];
}

export function addMenuApi(data: Record<string, any>) {
  return requestClient.post('/system/menu', data);
}

export function updateMenuApi(data: Record<string, any>) {
  return requestClient.put('/system/menu', data);
}

export function deleteMenuApi(menuId: number) {
  return requestClient.delete(`/system/menu/${menuId}`);
}

export interface SysDictType {
  createTime?: string;
  dictId: number;
  dictName?: string;
  dictType: string;
  remark?: string;
  status?: string;
}

export interface SysDictData {
  cssClass?: string;
  dictCode: number;
  dictLabel: string;
  dictSort?: number;
  dictType?: string;
  dictValue: string;
  isDefault?: string;
  listClass?: string;
  remark?: string;
  status?: string;
}

export async function getDictTypeListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysDictType>>(
    '/system/dict/type/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        dictName: formValues?.dictName || undefined,
        dictType: formValues?.dictType || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getDictTypeDetailApi(dictId: number) {
  const res = await requestClient.get<{ data?: SysDictType }>(
    `/system/dict/type/${dictId}`,
  );
  return res.data;
}

export function addDictTypeApi(data: Record<string, any>) {
  return requestClient.post('/system/dict/type', data);
}

export function updateDictTypeApi(data: Record<string, any>) {
  return requestClient.put('/system/dict/type', data);
}

export function deleteDictTypeApi(dictId: number) {
  return requestClient.delete(`/system/dict/type/${dictId}`);
}

export async function getDictDataListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysDictData>>(
    '/system/dict/data/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        dictType: formValues?.dictType || undefined,
        dictLabel: formValues?.dictLabel || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getDictDataDetailApi(dictCode: number) {
  const res = await requestClient.get<{ data?: SysDictData }>(
    `/system/dict/data/${dictCode}`,
  );
  return res.data;
}

export function addDictDataApi(data: Record<string, any>) {
  return requestClient.post('/system/dict/data', data);
}

export function updateDictDataApi(data: Record<string, any>) {
  return requestClient.put('/system/dict/data', data);
}

export function deleteDictDataApi(dictCode: number) {
  return requestClient.delete(`/system/dict/data/${dictCode}`);
}

/** 字典类型下拉 GET /system/dict/type/optionselect */
export async function getDictTypeOptionselectApi() {
  const res = await requestClient.get<{ data?: SysDictType[] }>(
    '/system/dict/type/optionselect',
  );
  return res.data ?? [];
}

export interface SysConfig {
  configId: number;
  configKey: string;
  configName: string;
  configType?: string;
  configValue?: string;
  createTime?: string;
  remark?: string;
}

export async function getConfigListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysConfig>>(
    '/system/config/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        configName: formValues?.configName || undefined,
        configKey: formValues?.configKey || undefined,
        configType: formValues?.configType || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getConfigDetailApi(configId: number) {
  const res = await requestClient.get<{ data?: SysConfig }>(
    `/system/config/${configId}`,
  );
  return res.data;
}

export function addConfigApi(data: Record<string, any>) {
  return requestClient.post('/system/config', data);
}

export function updateConfigApi(data: Record<string, any>) {
  return requestClient.put('/system/config', data);
}

export function deleteConfigApi(configId: number) {
  return requestClient.delete(`/system/config/${configId}`);
}

export interface SysNotice {
  createBy?: string;
  createTime?: string;
  noticeContent?: string;
  noticeId: number;
  noticeTitle: string;
  noticeType?: string;
  status?: string;
}

export async function getNoticeListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysNotice>>(
    '/system/notice/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        noticeTitle: formValues?.noticeTitle || undefined,
        noticeType: formValues?.noticeType || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getNoticeDetailApi(noticeId: number) {
  const res = await requestClient.get<{ data?: SysNotice }>(
    `/system/notice/${noticeId}`,
  );
  return res.data;
}

export function addNoticeApi(data: Record<string, any>) {
  return requestClient.post('/system/notice', data);
}

export function updateNoticeApi(data: Record<string, any>) {
  return requestClient.put('/system/notice', data);
}

export function deleteNoticeApi(noticeId: number) {
  return requestClient.delete(`/system/notice/${noticeId}`);
}

export interface SysOperLog {
  businessType?: number;
  costTime?: number;
  errorMsg?: string;
  jsonResult?: string;
  method?: string;
  operId: number;
  operIp?: string;
  operLocation?: string;
  operName?: string;
  operParam?: string;
  operTime?: string;
  operUrl?: string;
  requestMethod?: string;
  status?: number;
  title?: string;
}

export async function getOperLogListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysOperLog>>(
    '/monitor/operlog/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        title: formValues?.title || undefined,
        operName: formValues?.operName || undefined,
        businessType: formValues?.businessType || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export function deleteOperLogApi(operIds: number[]) {
  return requestClient.delete(`/monitor/operlog/${operIds.join(',')}`);
}

export function cleanOperLogApi() {
  return requestClient.delete('/monitor/operlog/clean');
}

export interface SysLogininfor {
  browser?: string;
  infoId: number;
  ipaddr?: string;
  loginLocation?: string;
  loginTime?: string;
  msg?: string;
  os?: string;
  status?: string;
  userName?: string;
}

export async function getLogininforListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysLogininfor>>(
    '/monitor/logininfor/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        ipaddr: formValues?.ipaddr || undefined,
        userName: formValues?.userName || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export function deleteLogininforApi(infoIds: number[]) {
  return requestClient.delete(`/monitor/logininfor/${infoIds.join(',')}`);
}

export function cleanLogininforApi() {
  return requestClient.delete('/monitor/logininfor/clean');
}

export function unlockLogininforApi(userName: string) {
  return requestClient.get(`/monitor/logininfor/unlock/${userName}`);
}

export interface SysOnline {
  browser?: string;
  deptName?: string;
  ipaddr?: string;
  loginLocation?: string;
  loginTime?: string;
  os?: string;
  tokenId: string;
  userName?: string;
}

export async function getOnlineListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysOnline>>(
    '/monitor/online/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        ipaddr: formValues?.ipaddr || undefined,
        userName: formValues?.userName || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export function forceLogoutApi(tokenId: string) {
  return requestClient.delete(`/monitor/online/${tokenId}`);
}

export interface CacheNameItem {
  cacheKey?: string;
  cacheName: string;
  remark?: string;
}

export interface CacheValueItem {
  cacheKey: string;
  cacheName: string;
  cacheValue: string;
}

export async function getCacheInfoApi() {
  const res = await requestClient.get<{ data?: Record<string, any> }>(
    '/monitor/cache',
  );
  return res.data ?? {};
}

export async function getCacheNamesApi() {
  const res = await requestClient.get<{ data?: CacheNameItem[] }>(
    '/monitor/cache/getNames',
  );
  return res.data ?? [];
}

export async function getCacheKeysApi(cacheName: string) {
  const res = await requestClient.get<{ data?: string[] }>(
    `/monitor/cache/getKeys/${cacheName}`,
  );
  return res.data ?? [];
}

export async function getCacheValueApi(cacheName: string, cacheKey: string) {
  const res = await requestClient.get<{ data?: CacheValueItem }>(
    `/monitor/cache/getValue/${cacheName}/${cacheKey}`,
  );
  return res.data;
}

export function clearCacheNameApi(cacheName: string) {
  return requestClient.delete(`/monitor/cache/clearCacheName/${cacheName}`);
}

export function clearCacheKeyApi(cacheKey: string) {
  return requestClient.delete(`/monitor/cache/clearCacheKey/${cacheKey}`);
}

export function clearCacheAllApi() {
  return requestClient.delete('/monitor/cache/clearCacheAll');
}

/** 用户授权角色信息 GET /system/user/authRole/{userId} */
export async function getUserAuthRoleApi(userId: number) {
  const res = await requestClient.get<{
    data?: { roles?: Record<string, any>[]; user?: Record<string, any> };
  }>(`/system/user/authRole/${userId}`);
  return res.data ?? {};
}

/** 用户授权角色 PUT /system/user/authRole(参数型,roleIds 逗号拼接) */
export function updateUserAuthRoleApi(userId: number, roleIds: number[]) {
  return requestClient.put('/system/user/authRole', null, {
    params: { userId, roleIds: roleIds.join(',') },
  });
}

/** 已分配用户列表 GET /system/role/authUser/allocatedList */
export async function getAllocatedUserListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<Record<string, any>>>(
    '/system/role/authUser/allocatedList',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        roleId: formValues?.roleId,
        userName: formValues?.userName || undefined,
        phonenumber: formValues?.phonenumber || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 未分配用户列表 GET /system/role/authUser/unallocatedList */
export async function getUnallocatedUserListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<Record<string, any>>>(
    '/system/role/authUser/unallocatedList',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        roleId: formValues?.roleId,
        userName: formValues?.userName || undefined,
        phonenumber: formValues?.phonenumber || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 批量取消授权 PUT /system/role/authUser/cancelAll(参数型) */
export function cancelAuthUserAllApi(roleId: number, userIds: number[]) {
  return requestClient.put('/system/role/authUser/cancelAll', null, {
    params: { roleId, userIds: userIds.join(',') },
  });
}

/** 批量授权用户 PUT /system/role/authUser/selectAll(参数型) */
export function selectAuthUserAllApi(roleId: number, userIds: number[]) {
  return requestClient.put('/system/role/authUser/selectAll', null, {
    params: { roleId, userIds: userIds.join(',') },
  });
}

/** 批量级联删除菜单 DELETE /system/menu/cascade/{menuIds} */
export function deleteMenuBatchApi(ids: number[]) {
  return requestClient.delete(`/system/menu/cascade/${ids.join(',')}`);
}

export interface MenuAuthRoleData {
  checkedRoleIds: number[];
  roles: Record<string, any>[];
}

/** 查询菜单的角色授权信息 GET /system/menu/authRole/{menuId} */
export async function getMenuAuthRoleApi(
  menuId: number,
): Promise<MenuAuthRoleData> {
  const res = await requestClient.get<{ data?: MenuAuthRoleData }>(
    `/system/menu/authRole/${menuId}`,
  );
  return {
    checkedRoleIds: (res.data?.checkedRoleIds ?? []).map(Number),
    roles: res.data?.roles ?? [],
  };
}

/** 保存菜单的角色授权 PUT /system/menu/authRole */
export function updateMenuAuthRoleApi(menuId: number, roleIds: number[]) {
  return requestClient.put('/system/menu/authRole', { menuId, roleIds });
}

export interface MenuAuthUser {
  deptName?: string;
  nickName?: string;
  roleNames?: string;
  userId: number;
  userName?: string;
}

/** 查询拥有菜单权限的用户 GET /system/menu/authUsers/{menuId} */
export async function getMenuAuthUsersApi(
  menuId: number,
): Promise<MenuAuthUser[]> {
  const res = await requestClient.get<{ data?: MenuAuthUser[] }>(
    `/system/menu/authUsers/${menuId}`,
  );
  return res.data ?? [];
}
