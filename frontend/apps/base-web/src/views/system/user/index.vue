<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysDept, SysPost, SysRole, SysUser } from '#/api/system';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Table,
} from 'ant-design-vue';

import {
  addUserApi,
  appendUserAuthRoleApi,
  deleteUserApi,
  getDeptListApi,
  getPostOptionselectApi,
  getRoleOptionselectApi,
  getUserDetailApi,
  getUserListApi,
  resetUserPwdApi,
  resetUserPwdBatchApi,
  updateUserApi,
} from '#/api/system';
import { getUserAuthRoleApi, updateUserAuthRoleApi } from '#/api/system-admin';

defineOptions({ name: 'SystemUser' });

const tablePageRef = ref();
const deptOptions = ref<SysDept[]>([]);
const postOptions = ref<SysPost[]>([]);
const roleOptions = ref<SysRole[]>([]);
const refreshKey = ref(0);

function getSelectedUsers(): SysUser[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as SysUser[];
}

function confirmBatchDeleteUser() {
  const rows = getSelectedUsers();
  if (rows.length === 0) {
    message.warning('请先勾选要删除的用户');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 个用户?`,
    okType: 'danger',
    title: '批量删除用户',
    onOk: async () => {
      await deleteUserApi(rows.map((r) => r.userId).join(','));
      message.success('选中的用户已删除');
      refreshKey.value++;
    },
  });
}

function confirmDeleteUser(row: SysUser) {
  Modal.confirm({
    content: `确认删除用户「${row.nickName || row.userName}」?`,
    okType: 'danger',
    title: '删除用户',
    onOk: async () => {
      await deleteUserApi(row.userId);
      message.success('用户已删除');
      refreshKey.value++;
    },
  });
}

const deptSelectOptions = computed(() =>
  deptOptions.value.map((d) => ({ label: d.deptName ?? '', value: d.deptId })),
);

onMounted(async () => {
  [deptOptions.value, postOptions.value, roleOptions.value] = await Promise.all(
    [getDeptListApi(), getPostOptionselectApi(), getRoleOptionselectApi()],
  );
});

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入用户账号' },
      fieldName: 'userName',
      label: '用户账号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入手机号码' },
      fieldName: 'phonenumber',
      label: '手机号码',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '正常', value: '0' },
          { label: '停用', value: '1' },
        ],
        placeholder: '请选择状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  checkboxConfig: { checkMethod: ({ row }: any) => row.userId !== 1 },
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'userName', title: '用户账号', minWidth: 100 },
    { field: 'nickName', title: '用户名称', minWidth: 100 },
    { field: 'deptName', title: '归属部门', minWidth: 120 },
    { field: 'phonenumber', title: '手机号码', width: 130 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 300,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getUserListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: {
    custom: true,
    refresh: true,
    zoom: true,
  },
};

const userEditOpen = ref(false);
const userEditLoading = ref(false);
const userSaving = ref(false);
const editingUserId = ref<null | number>(null);
const userEditRoles = ref<SysRole[]>([]);
const userEditPosts = ref<SysPost[]>([]);
const userForm = reactive({
  deptId: undefined as number | undefined,
  email: '',
  nickName: '',
  password: '',
  phonenumber: '',
  postIds: [] as number[],
  roleIds: [] as number[],
  sex: '2',
  status: '0',
  userName: '',
});

function openCreate() {
  editingUserId.value = null;
  userForm.userName = '';
  userForm.nickName = '';
  userForm.password = '';
  userForm.deptId =
    deptOptions.value.find((d) => d.parentId === 0)?.deptId ??
    deptOptions.value[0]?.deptId;
  userForm.phonenumber = '';
  userForm.email = '';
  userForm.sex = '2';
  userForm.status = '0';
  userForm.postIds = [];
  userForm.roleIds = [];
  userEditRoles.value = roleOptions.value;
  userEditPosts.value = postOptions.value;
  userEditLoading.value = false;
  userEditOpen.value = true;
}

async function openEdit(row: SysUser) {
  editingUserId.value = row.userId;
  userEditOpen.value = true;
  userEditLoading.value = true;
  userEditRoles.value = roleOptions.value;
  userEditPosts.value = postOptions.value;
  try {
    const detail = await getUserDetailApi(row.userId);
    const user = detail.user;
    userForm.userName = user.userName ?? '';
    userForm.nickName = user.nickName ?? '';
    userForm.deptId = user.deptId;
    userForm.phonenumber = user.phonenumber ?? '';
    userForm.email = user.email ?? '';
    userForm.sex = user.sex ?? '2';
    userForm.status = user.status ?? '0';
    userForm.postIds = detail.postIds ?? [];
    userForm.roleIds = detail.roleIds ?? [];
    if (detail.roles.length > 0) userEditRoles.value = detail.roles;
    if (detail.posts.length > 0) userEditPosts.value = detail.posts;
  } finally {
    userEditLoading.value = false;
  }
}

async function submitUser() {
  if (!userForm.userName.trim() || !userForm.nickName.trim()) {
    message.warning('请填写用户账号与用户名称');
    return;
  }
  if (!editingUserId.value) {
    if (!userForm.deptId) {
      message.warning('请选择归属部门');
      return;
    }
    if (
      !userForm.password ||
      userForm.password.length < 5 ||
      userForm.password.length > 20
    ) {
      message.warning('用户密码长度需为 5-20 位');
      return;
    }
    if (userForm.roleIds.length === 0) {
      message.warning('请至少选择一个角色');
      return;
    }
  }
  userSaving.value = true;
  try {
    const payload = {
      userName: userForm.userName.trim(),
      nickName: userForm.nickName.trim(),
      deptId: userForm.deptId ?? null,
      phonenumber: userForm.phonenumber.trim(),
      email: userForm.email.trim(),
      sex: userForm.sex,
      status: userForm.status,
      postIds: userForm.postIds,
      roleIds: userForm.roleIds,
    };
    if (editingUserId.value) {
      await updateUserApi({ userId: editingUserId.value, ...payload });
      message.success('用户信息已更新');
    } else {
      await addUserApi({ ...payload, password: userForm.password });
      message.success('用户已新增');
    }
    userEditOpen.value = false;
    refreshKey.value++;
  } finally {
    userSaving.value = false;
  }
}

const resetPwdOpen = ref(false);
const resetPwdSaving = ref(false);
const resetPwdUserId = ref<null | number>(null);
const resetPwdUserName = ref('');
const resetPwdForm = reactive({
  confirmPassword: '',
  password: '',
});

function openResetPwd(row: SysUser) {
  resetPwdUserId.value = row.userId;
  resetPwdUserName.value = row.nickName || row.userName || '';
  resetPwdForm.password = '';
  resetPwdForm.confirmPassword = '';
  resetPwdOpen.value = true;
}

async function submitResetPwd() {
  if (!resetPwdUserId.value) return;
  if (
    !resetPwdForm.password ||
    resetPwdForm.password.length < 5 ||
    resetPwdForm.password.length > 20
  ) {
    message.warning('新密码长度需为 5-20 位');
    return;
  }
  if (resetPwdForm.password !== resetPwdForm.confirmPassword) {
    message.warning('两次输入的密码不一致');
    return;
  }
  resetPwdSaving.value = true;
  try {
    await resetUserPwdApi({
      userId: resetPwdUserId.value,
      password: resetPwdForm.password,
    });
    message.success('密码已重置');
    resetPwdOpen.value = false;
  } finally {
    resetPwdSaving.value = false;
  }
}

const authRoleOpen = ref(false);
const authRoleLoading = ref(false);
const authRoleSaving = ref(false);
const authRoleUserId = ref<null | number>(null);
const authRoleUser = ref<Record<string, any>>({});
const authRoleRoles = ref<Record<string, any>[]>([]);
const authRoleSelected = ref<number[]>([]);

const authRoleColumns = [
  { dataIndex: 'roleName', title: '角色名称' },
  { dataIndex: 'roleKey', title: '权限字符' },
  { dataIndex: 'createTime', title: '创建时间', width: 180 },
];

async function openAuthRole(row: SysUser) {
  authRoleUserId.value = row.userId;
  authRoleOpen.value = true;
  authRoleLoading.value = true;
  authRoleUser.value = {};
  authRoleRoles.value = [];
  authRoleSelected.value = [];
  try {
    const info = await getUserAuthRoleApi(row.userId);
    authRoleUser.value = info.user ?? {};
    authRoleRoles.value = info.roles ?? [];
    authRoleSelected.value = authRoleRoles.value
      .filter((r) => r.flag)
      .map((r) => r.roleId);
  } finally {
    authRoleLoading.value = false;
  }
}

async function submitAuthRole() {
  if (!authRoleUserId.value) return;
  authRoleSaving.value = true;
  try {
    await updateUserAuthRoleApi(authRoleUserId.value, authRoleSelected.value);
    message.success('用户角色已更新');
    authRoleOpen.value = false;
    refreshKey.value++;
  } finally {
    authRoleSaving.value = false;
  }
}

const batchResetOpen = ref(false);
const batchResetSaving = ref(false);
const batchResetUserIds = ref<number[]>([]);
const batchResetForm = reactive({
  confirmPassword: '',
  password: '',
});

function openBatchResetPwd() {
  const rows = getSelectedUsers();
  if (rows.length === 0) {
    message.warning('请先勾选要重置密码的用户');
    return;
  }
  batchResetUserIds.value = rows.map((r) => r.userId);
  batchResetForm.password = '';
  batchResetForm.confirmPassword = '';
  batchResetOpen.value = true;
}

async function submitBatchResetPwd() {
  if (
    !batchResetForm.password ||
    batchResetForm.password.length < 5 ||
    batchResetForm.password.length > 20
  ) {
    message.warning('新密码长度需为 5-20 位');
    return;
  }
  if (batchResetForm.password !== batchResetForm.confirmPassword) {
    message.warning('两次输入的密码不一致');
    return;
  }
  batchResetSaving.value = true;
  try {
    await resetUserPwdBatchApi({
      userIds: batchResetUserIds.value,
      password: batchResetForm.password,
    });
    message.success(`已重置 ${batchResetUserIds.value.length} 个用户的密码`);
    batchResetOpen.value = false;
    refreshKey.value++;
  } finally {
    batchResetSaving.value = false;
  }
}

const batchAuthOpen = ref(false);
const batchAuthSaving = ref(false);
const batchAuthUserIds = ref<number[]>([]);
const batchAuthRoles = ref<Record<string, any>[]>([]);
const batchAuthSelected = ref<number[]>([]);

function openBatchAuthRole() {
  const rows = getSelectedUsers();
  if (rows.length === 0) {
    message.warning('请先勾选要分配角色的用户');
    return;
  }
  batchAuthUserIds.value = rows.map((r) => r.userId);
  batchAuthRoles.value = roleOptions.value.filter((r) => r.roleId !== 1);
  batchAuthSelected.value = [];
  batchAuthOpen.value = true;
}

async function submitBatchAuthRole() {
  if (batchAuthSelected.value.length === 0) {
    message.warning('请至少选择一个要追加的角色');
    return;
  }
  batchAuthSaving.value = true;
  try {
    await appendUserAuthRoleApi(
      batchAuthUserIds.value,
      batchAuthSelected.value,
    );
    message.success(
      `已为 ${batchAuthUserIds.value.length} 个用户追加 ${batchAuthSelected.value.length} 个角色`,
    );
    batchAuthOpen.value = false;
    refreshKey.value++;
  } finally {
    batchAuthSaving.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openCreate">新增用户</Button>
      <Button @click="openBatchResetPwd">批量重置密码</Button>
      <Button @click="openBatchAuthRole">批量分配角色</Button>
      <Button danger @click="confirmBatchDeleteUser">批量删除</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :text="row.status === '0' ? '正常' : '停用'" />
    </template>
    <template #action="{ row }">
      <template v-if="row.userId !== 1">
        <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
        <Button size="small" type="link" @click="openAuthRole(row)">
          分配角色
        </Button>
        <Button size="small" type="link" @click="openResetPwd(row)">
          重置密码
        </Button>
        <Button danger size="small" type="link" @click="confirmDeleteUser(row)">
          删除
        </Button>
      </template>
      <span v-else class="sub-text">—</span>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="userEditOpen"
    :confirm-loading="userSaving"
    ok-text="保存"
    :title="
      editingUserId
        ? `编辑用户 · ${userForm.nickName || userForm.userName}`
        : '新增用户'
    "
    wrap-class-name="base-modal-md"
    @ok="submitUser"
  >
    <Spin :spinning="userEditLoading">
      <Form class="user-edit-form" layout="vertical">
        <div class="base-form-grid-2">
          <FormItem label="用户账号" required>
            <Input
              v-model:value="userForm.userName"
              :maxlength="30"
              placeholder="请输入用户账号"
            />
          </FormItem>
          <FormItem label="用户名称" required>
            <Input
              v-model:value="userForm.nickName"
              :maxlength="30"
              placeholder="请输入用户名称"
            />
          </FormItem>
          <FormItem v-if="!editingUserId" label="用户密码" required>
            <Input.Password
              v-model:value="userForm.password"
              :maxlength="20"
              placeholder="请输入用户密码（5-20 位）"
            />
          </FormItem>
          <FormItem label="归属部门">
            <Select
              v-model:value="userForm.deptId"
              :options="deptSelectOptions"
              allow-clear
              option-filter-prop="label"
              placeholder="请选择归属部门"
              show-search
            />
          </FormItem>
          <FormItem label="手机号码">
            <Input
              v-model:value="userForm.phonenumber"
              :maxlength="11"
              placeholder="请输入手机号码"
            />
          </FormItem>
          <FormItem label="邮箱">
            <Input
              v-model:value="userForm.email"
              :maxlength="50"
              placeholder="请输入邮箱"
            />
          </FormItem>
          <FormItem label="性别">
            <Select
              v-model:value="userForm.sex"
              :options="[
                { label: '男', value: '0' },
                { label: '女', value: '1' },
                { label: '未知', value: '2' },
              ]"
            />
          </FormItem>
          <FormItem label="岗位">
            <Select
              v-model:value="userForm.postIds"
              :options="
                userEditPosts.map((p) => ({
                  label: p.postName,
                  value: p.postId,
                }))
              "
              mode="multiple"
              option-filter-prop="label"
              placeholder="请选择岗位"
              show-search
            />
          </FormItem>
          <FormItem label="角色">
            <Select
              v-model:value="userForm.roleIds"
              :options="
                userEditRoles.map((r) => ({
                  label: r.roleName,
                  value: r.roleId,
                }))
              "
              mode="multiple"
              option-filter-prop="label"
              placeholder="请选择角色"
              show-search
            />
          </FormItem>
          <FormItem label="状态">
            <Select
              v-model:value="userForm.status"
              :options="[
                { label: '正常', value: '0' },
                { label: '停用', value: '1' },
              ]"
            />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>

  <Modal
    v-model:open="resetPwdOpen"
    :confirm-loading="resetPwdSaving"
    ok-text="确定"
    :title="`重置密码 · ${resetPwdUserName}`"
    wrap-class-name="base-modal-sm"
    @ok="submitResetPwd"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="新密码" required>
          <Input.Password
            v-model:value="resetPwdForm.password"
            :maxlength="20"
            placeholder="请输入新密码（5-20 位）"
          />
        </FormItem>
        <FormItem label="确认密码" required>
          <Input.Password
            v-model:value="resetPwdForm.confirmPassword"
            :maxlength="20"
            placeholder="请再次输入新密码"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="authRoleOpen"
    :confirm-loading="authRoleSaving"
    ok-text="提交"
    :title="`分配角色 · ${authRoleUser.nickName || authRoleUser.userName || ''}`"
    wrap-class-name="base-modal-lg"
    @ok="submitAuthRole"
  >
    <Spin :spinning="authRoleLoading">
      <Descriptions bordered :column="3" size="small">
        <DescriptionsItem label="用户账号">
          {{ authRoleUser.userName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="用户名称">
          {{ authRoleUser.nickName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="所属部门">
          {{ authRoleUser.dept?.deptName ?? '—' }}
        </DescriptionsItem>
      </Descriptions>
      <Table
        :columns="authRoleColumns"
        :data-source="authRoleRoles"
        :pagination="false"
        :row-selection="{
          selectedRowKeys: authRoleSelected,
          onChange: (keys: any[]) => (authRoleSelected = keys.map(Number)),
        }"
        row-key="roleId"
        size="middle"
        style="margin-top: 16px"
      />
    </Spin>
  </Modal>

  <Modal
    v-model:open="batchResetOpen"
    :confirm-loading="batchResetSaving"
    ok-text="确定"
    :title="`批量重置密码 · 已选 ${batchResetUserIds.length} 个用户`"
    wrap-class-name="base-modal-sm"
    @ok="submitBatchResetPwd"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="新密码" required>
          <Input.Password
            v-model:value="batchResetForm.password"
            :maxlength="20"
            placeholder="统一设置的新密码（5-20 位）"
          />
        </FormItem>
        <FormItem label="确认密码" required>
          <Input.Password
            v-model:value="batchResetForm.confirmPassword"
            :maxlength="20"
            placeholder="请再次输入新密码"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="batchAuthOpen"
    :confirm-loading="batchAuthSaving"
    ok-text="提交"
    :title="`批量分配角色 · 已选 ${batchAuthUserIds.length} 个用户`"
    wrap-class-name="base-modal-lg"
    @ok="submitBatchAuthRole"
  >
    <p class="batch-auth-tip">
      勾选的角色将追加到所选用户，用户已有角色不受影响。
    </p>
    <Table
      :columns="authRoleColumns"
      :data-source="batchAuthRoles"
      :pagination="false"
      :row-selection="{
        selectedRowKeys: batchAuthSelected,
        onChange: (keys: any[]) => (batchAuthSelected = keys.map(Number)),
      }"
      row-key="roleId"
      size="middle"
    />
  </Modal>
</template>

<style scoped>
.sub-text {
  color: var(--base-muted);
}

.batch-auth-tip {
  margin-bottom: 12px;
  color: var(--base-muted);
}

.user-edit-form :deep(.ant-form-item) {
  margin-bottom: 14px;
}
</style>
