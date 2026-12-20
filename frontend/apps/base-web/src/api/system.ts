import { baseRequestClient, requestClient } from '#/api/request';
import { encryptRequestBody } from '#/utils/crypto';

/** RuoYi 分页列表通用响应 */
interface PlusListResult<T> {
  code: number;
  msg?: string;
  rows?: T[];
  total?: number;
}

export interface SysUser {
  avatar?: string;
  createTime?: string;
  deptId?: number;
  deptName?: string;
  email?: string;
  nickName?: string;
  phonenumber?: string;
  sex?: string;
  status?: string;
  userId: number;
  userName?: string;
}

export interface SysDept {
  createTime?: string;
  deptId: number;
  deptName?: string;
  email?: string;
  leader?: string;
  orderNum?: number;
  parentId?: number;
  phone?: string;
  status?: string;
}

export interface SysPost {
  createTime?: string;
  postCode?: string;
  postId: number;
  postName?: string;
  postSort?: number;
  remark?: string;
  status?: string;
}

export interface SysRole {
  createTime?: string;
  dataScope?: string;
  menuCheckStrictly?: boolean;
  remark?: string;
  roleId: number;
  roleKey?: string;
  roleName?: string;
  roleSort?: number;
  status?: string;
}

export interface MenuTreeNode {
  children?: MenuTreeNode[];
  id: number;
  label: string;
}

export interface SysUserDetail {
  postIds: number[];
  posts: SysPost[];
  roleIds: number[];
  roles: SysRole[];
  user: SysUser;
}

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

/** 用户列表(RuoYi: GET /system/user/list) */
export async function getUserListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysUser>>(
    '/system/user/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        userName: formValues?.userName || undefined,
        phonenumber: formValues?.phonenumber || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 用户详情(Plus: GET /system/user/{userId} → data{user,roleIds,roles,postIds,posts}) */
export async function getUserDetailApi(userId: number): Promise<SysUserDetail> {
  const res = await requestClient.get<{ data?: Partial<SysUserDetail> }>(
    `/system/user/${userId}`,
  );
  const d = res.data ?? {};
  return {
    postIds: d.postIds ?? [],
    posts: d.posts ?? [],
    roleIds: d.roleIds ?? [],
    roles: d.roles ?? [],
    user: d.user ?? ({} as SysUser),
  };
}

/** 新增用户(RuoYi-Plus: POST /system/user) */
export function addUserApi(data: Record<string, any>) {
  return requestClient.post('/system/user', data);
}

/** 修改用户(RuoYi: PUT /system/user) */
export function updateUserApi(data: Record<string, any>) {
  return requestClient.put('/system/user', data);
}

/** 部门详情(RuoYi: GET /system/dept/{deptId}) */
export async function getDeptDetailApi(deptId: number) {
  const res = await requestClient.get<{ data: SysDept }>(
    `/system/dept/${deptId}`,
  );
  return res.data;
}

/** 新增部门(RuoYi: POST /system/dept) */
export function addDeptApi(data: Record<string, any>) {
  return requestClient.post('/system/dept', data);
}

/** 修改部门(RuoYi: PUT /system/dept) */
export function updateDeptApi(data: Record<string, any>) {
  return requestClient.put('/system/dept', data);
}

/** 岗位下拉(RuoYi: GET /system/post/optionselect) */
export async function getPostOptionselectApi() {
  const res = await requestClient.get<{ data?: SysPost[] }>(
    '/system/post/optionselect',
  );
  return res.data ?? [];
}

/** 新增岗位(RuoYi: POST /system/post) */
export function addPostApi(data: Record<string, any>) {
  return requestClient.post('/system/post', data);
}

/** 修改岗位(RuoYi: PUT /system/post) */
export function updatePostApi(data: Record<string, any>) {
  return requestClient.put('/system/post', data);
}

/** 角色下拉(RuoYi: GET /system/role/optionselect) */
export async function getRoleOptionselectApi() {
  const res = await requestClient.get<{ data?: SysRole[] }>(
    '/system/role/optionselect',
  );
  return res.data ?? [];
}

/** 角色详情(RuoYi: GET /system/role/{roleId}) */
export async function getRoleDetailApi(roleId: number) {
  const res = await requestClient.get<{ data?: SysRole }>(
    `/system/role/${roleId}`,
  );
  if (!res.data) throw new Error('角色不存在');
  return res.data;
}

/** 角色菜单权限树(Plus: GET /system/menu/roleMenuTreeselect/{roleId} → data{checkedKeys,menus}) */
export async function getRoleMenuTreeselectApi(roleId: number) {
  const res = await requestClient.get<{
    data?: {
      checkedKeys?: number[];
      menus?: MenuTreeNode[];
    };
  }>(`/system/menu/roleMenuTreeselect/${roleId}`);
  return {
    checkedKeys: (res.data?.checkedKeys ?? []).map(Number),
    menus: res.data?.menus ?? [],
  };
}

/** 修改角色(RuoYi: PUT /system/role) */
export function updateRoleApi(data: Record<string, any>) {
  return requestClient.put('/system/role', data);
}

/** 部门列表(RuoYi: GET /system/dept/list, 不分页) */
export async function getDeptListApi(params?: Record<string, any>) {
  const res = await requestClient.get<{ data?: SysDept[] }>(
    '/system/dept/list',
    { params },
  );
  return res.data ?? [];
}

/** 用户下拉(RuoYi: GET /system/user/optionselect,不传 ids 返回全部正常用户) */
export async function getUserOptionselectApi() {
  const res = await requestClient.get<{
    data?: { nickName?: string; userId: number; userName?: string }[];
  }>('/system/user/optionselect');
  return res.data ?? [];
}

/** 选人弹窗用户行(roleIds/postIds 为逗号分隔 id 串) */
export interface UserPickerUser {
  deptId?: number;
  deptName?: string;
  nickName?: string;
  postIds?: string;
  roleIds?: string;
  userId: number;
  userName?: string;
}

/** 通用选人弹窗数据(GET /system/user/picker,登录即可用) */
export interface UserPickerData {
  depts: SysDept[];
  posts: SysPost[];
  roles: SysRole[];
  users: UserPickerUser[];
}

export async function getUserPickerApi(): Promise<UserPickerData> {
  const res = await requestClient.get<{ data?: UserPickerData }>(
    '/system/user/picker',
  );
  return res.data ?? { depts: [], posts: [], roles: [], users: [] };
}

/** 岗位列表(RuoYi: GET /system/post/list) */
export async function getPostListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysPost>>(
    '/system/post/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        postCode: formValues?.postCode || undefined,
        postName: formValues?.postName || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 角色列表(RuoYi: GET /system/role/list) */
export async function getRoleListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysRole>>(
    '/system/role/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        roleName: formValues?.roleName || undefined,
        roleKey: formValues?.roleKey || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export function deleteUserApi(ids: number | string) {
  return requestClient.delete(`/system/user/${ids}`);
}

/** 重置用户密码(Plus: PUT /system/user/resetPwd 带 @ApiEncrypt,请求体必须加密) */
export function resetUserPwdApi(data: { password: string; userId: number }) {
  const { body, encryptKey } = encryptRequestBody(data);
  return baseRequestClient.put('/system/user/resetPwd', body, {
    headers: { 'encrypt-key': encryptKey },
  });
}

export function deleteRoleApi(ids: number | string) {
  return requestClient.delete(`/system/role/${ids}`);
}

export function deleteDeptApi(deptId: number) {
  return requestClient.delete(`/system/dept/${deptId}`);
}

export function deletePostApi(ids: number | string) {
  return requestClient.delete(`/system/post/${ids}`);
}

export function addRoleApi(data: Record<string, any>) {
  return requestClient.post('/system/role', data);
}

/** 批量重置密码(Plus: PUT /system/user/resetPwdBatch, 请求体必须加密) */
export function resetUserPwdBatchApi(data: {
  password: string;
  userIds: number[];
}) {
  const { body, encryptKey } = encryptRequestBody(data);
  return baseRequestClient.put('/system/user/resetPwdBatch', body, {
    headers: { 'encrypt-key': encryptKey },
  });
}

/** 批量追加用户角色(不覆盖已有角色) PUT /system/user/authRoleAppend */
export function appendUserAuthRoleApi(userIds: number[], roleIds: number[]) {
  return requestClient.put('/system/user/authRoleAppend', { roleIds, userIds });
}

/** 批量调整用户部门(覆盖原部门) PUT /system/user/assignDept */
export function assignUserDeptApi(deptId: number, userIds: number[]) {
  return requestClient.put('/system/user/assignDept', { deptId, userIds });
}

/** 批量追加用户岗位(不覆盖已有岗位) PUT /system/user/assignPost */
export function assignUserPostApi(postId: number, userIds: number[]) {
  return requestClient.put('/system/user/assignPost', { postId, userIds });
}

/** 批量删除部门 DELETE /system/dept/batch/{deptIds} */
export function deleteDeptBatchApi(ids: number[]) {
  return requestClient.delete(`/system/dept/batch/${ids.join(',')}`);
}

/** 保存角色菜单权限(权限管理) PUT /system/role/menu */
export function updateRoleMenuApi(roleId: number, menuIds: number[]) {
  return requestClient.put('/system/role/menu', { menuIds, roleId });
}
