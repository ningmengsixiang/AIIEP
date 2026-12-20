<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysRole } from '#/api/system';

import { computed, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  addRoleApi,
  deleteRoleApi,
  getRoleListApi,
  updateRoleApi,
  updateRoleMenuApi,
} from '#/api/system';
import {
  cancelAuthUserAllApi,
  getAllocatedUserListApi,
  getUnallocatedUserListApi,
  selectAuthUserAllApi,
} from '#/api/system-admin';

import RoleMenuTree from './components/RoleMenuTree.vue';

defineOptions({ name: 'SystemRole' });

const tablePageRef = ref();
const refreshKey = ref(0);

function getSelectedRoles(): SysRole[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as SysRole[];
}

function confirmBatchDeleteRole() {
  const rows = getSelectedRoles();
  if (rows.length === 0) {
    message.warning('请先勾选要删除的角色');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 个角色?已分配用户需先取消授权`,
    okType: 'danger',
    title: '批量删除角色',
    onOk: async () => {
      await deleteRoleApi(rows.map((r) => r.roleId).join(','));
      message.success('选中的角色已删除');
      refreshKey.value++;
    },
  });
}

function confirmDeleteRole(row: SysRole) {
  Modal.confirm({
    content: `确认删除角色「${row.roleName}»?已分配用户需先取消授权`,
    okType: 'danger',
    title: '删除角色',
    onOk: async () => {
      await deleteRoleApi(row.roleId);
      message.success('角色已删除');
      refreshKey.value++;
    },
  });
}

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入角色名称' },
      fieldName: 'roleName',
      label: '角色名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入权限字符' },
      fieldName: 'roleKey',
      label: '权限字符',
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

const dataScopeOptions = [
  { label: '全部数据权限', value: '1' },
  { label: '自定数据权限', value: '2' },
  { label: '本部门数据权限', value: '3' },
  { label: '本部门及以下数据权限', value: '4' },
  { label: '仅本人数据权限', value: '5' },
];

const gridOptions: VxeTableGridOptions = {
  checkboxConfig: { checkMethod: ({ row }: any) => row.roleId !== 1 },
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'roleName', title: '角色名称', minWidth: 150 },
    { field: 'roleKey', title: '权限字符', minWidth: 150 },
    { field: 'roleSort', title: '显示顺序', width: 90 },
    {
      field: 'dataScope',
      formatter: ({ cellValue }: any) =>
        dataScopeOptions.find((o) => o.value === cellValue)?.label ?? '-',
      title: '数据范围',
      width: 180,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'remark', title: '备注', minWidth: 140 },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 320,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getRoleListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: {
    custom: true,
    refresh: true,
    zoom: true,
  },
};

const editOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const editStrictly = ref(true);
const editTreeRef = ref<InstanceType<typeof RoleMenuTree>>();
const roleForm = reactive({
  dataScope: '1',
  remark: '',
  roleKey: '',
  roleName: '',
  roleSort: 0,
  status: '0',
});

function openCreate() {
  editingId.value = null;
  roleForm.roleName = '';
  roleForm.roleKey = '';
  roleForm.roleSort = 0;
  roleForm.dataScope = '1';
  roleForm.status = '0';
  roleForm.remark = '';
  editStrictly.value = true;
  editOpen.value = true;
}

function openEdit(row: SysRole) {
  editingId.value = row.roleId;
  roleForm.roleName = row.roleName ?? '';
  roleForm.roleKey = row.roleKey ?? '';
  roleForm.roleSort = row.roleSort ?? 0;
  roleForm.dataScope = row.dataScope ?? '1';
  roleForm.status = row.status ?? '0';
  roleForm.remark = row.remark ?? '';
  editStrictly.value = (row as any).menuCheckStrictly !== false;
  editOpen.value = true;
}

async function submitRole() {
  if (!roleForm.roleName.trim() || !roleForm.roleKey.trim()) {
    message.warning('请填写角色名称与权限字符');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      roleName: roleForm.roleName.trim(),
      roleKey: roleForm.roleKey.trim(),
      roleSort: roleForm.roleSort ?? 0,
      dataScope: roleForm.dataScope,
      status: roleForm.status,
      remark: roleForm.remark.trim(),
      menuCheckStrictly: editStrictly.value,
      menuIds: editTreeRef.value?.getCheckedKeys() ?? [],
    };
    if (editingId.value) {
      await updateRoleApi({ roleId: editingId.value, ...payload });
      message.success('角色与菜单权限已更新');
    } else {
      await addRoleApi(payload);
      message.success('角色已新增');
    }
    editOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

const permOpen = ref(false);
const permSaving = ref(false);
const permRole = ref<Record<string, any>>({});
const permTreeRef = ref<InstanceType<typeof RoleMenuTree>>();

function openPerm(row: SysRole) {
  permRole.value = row;
  permOpen.value = true;
}

async function submitPerm() {
  if (!permRole.value.roleId) return;
  permSaving.value = true;
  try {
    await updateRoleMenuApi(
      permRole.value.roleId,
      permTreeRef.value?.getCheckedKeys() ?? [],
    );
    message.success('角色菜单权限已更新');
    permOpen.value = false;
  } finally {
    permSaving.value = false;
  }
}

// ==================== 分配用户 ====================
const authUserOpen = ref(false);
const authUserLoading = ref(false);
const authUserSaving = ref(false);
const authUserRole = ref<Record<string, any>>({});
const authUserAll = ref<Record<string, any>[]>([]);
const authUserInitial = ref<number[]>([]);
const authUserSelected = ref<number[]>([]);
const authUserKeyword = ref('');

const authUserColumns = [
  { dataIndex: 'userName', title: '用户账号' },
  { dataIndex: 'nickName', title: '用户名称' },
  { dataIndex: 'phonenumber', title: '手机号码', width: 130 },
  { dataIndex: 'allocated', title: '授权状态', width: 100 },
];

const filteredAuthUsers = computed(() => {
  const kw = authUserKeyword.value.trim().toLowerCase();
  if (!kw) return authUserAll.value;
  return authUserAll.value.filter((u) =>
    [u.userName, u.nickName, u.phonenumber].some((v) =>
      String(v ?? '')
        .toLowerCase()
        .includes(kw),
    ),
  );
});

async function fetchRoleUsers(
  fn: typeof getAllocatedUserListApi,
  roleId: number,
) {
  const out: Record<string, any>[] = [];
  let pageNum = 1;
  for (;;) {
    const res = await fn({ currentPage: pageNum, pageSize: 200 }, { roleId });
    out.push(...res.items);
    if (res.items.length === 0 || out.length >= res.total) break;
    pageNum++;
  }
  return out;
}

async function openAuthUser(row: SysRole) {
  authUserRole.value = row;
  authUserOpen.value = true;
  authUserLoading.value = true;
  authUserKeyword.value = '';
  authUserAll.value = [];
  authUserInitial.value = [];
  authUserSelected.value = [];
  try {
    const [allocated, unallocated] = await Promise.all([
      fetchRoleUsers(getAllocatedUserListApi, row.roleId),
      fetchRoleUsers(getUnallocatedUserListApi, row.roleId),
    ]);
    authUserAll.value = [
      ...allocated.map((u) => ({ ...u, allocated: true })),
      ...unallocated.map((u) => ({ ...u, allocated: false })),
    ];
    authUserInitial.value = allocated.map((u) => u.userId);
    authUserSelected.value = [...authUserInitial.value];
  } finally {
    authUserLoading.value = false;
  }
}

async function submitAuthUser() {
  const roleId = authUserRole.value.roleId;
  if (!roleId) return;
  const desired = new Set(authUserSelected.value);
  const initial = new Set(authUserInitial.value);
  const toGrant = [...desired].filter((id) => !initial.has(id));
  const toCancel = [...initial].filter((id) => !desired.has(id));
  if (toGrant.length === 0 && toCancel.length === 0) {
    message.info('未做任何修改');
    authUserOpen.value = false;
    return;
  }
  authUserSaving.value = true;
  try {
    if (toGrant.length > 0) await selectAuthUserAllApi(roleId, toGrant);
    if (toCancel.length > 0) await cancelAuthUserAllApi(roleId, toCancel);
    message.success(
      `分配已更新:新增授权 ${toGrant.length} 人,取消授权 ${toCancel.length} 人`,
    );
    authUserOpen.value = false;
  } finally {
    authUserSaving.value = false;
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
      <Button type="primary" @click="openCreate">新增角色</Button>
      <Button danger @click="confirmBatchDeleteRole">批量删除</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :text="row.status === '0' ? '正常' : '停用'" />
    </template>
    <template #action="{ row }">
      <template v-if="row.roleId !== 1">
        <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
        <Button size="small" type="link" @click="openPerm(row)">
          权限管理
        </Button>
        <Button size="small" type="link" @click="openAuthUser(row)">
          分配用户
        </Button>
        <Button danger size="small" type="link" @click="confirmDeleteRole(row)">
          删除
        </Button>
      </template>
      <span v-else class="sub-text">—</span>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="saving"
    destroy-on-close
    ok-text="保存"
    :title="editingId ? `编辑角色 · ${roleForm.roleName}` : '新增角色'"
    wrap-class-name="base-modal-md"
    @ok="submitRole"
  >
    <Form layout="vertical">
      <!-- 复杂双栏布局(基本信息+权限树):md 档豁免,保留自定义 320px+1fr 网格,见 frontend/docs/UI规范.md -->
      <div class="role-edit-grid">
        <div class="role-edit-base">
          <FormItem label="角色名称" required>
            <Input
              v-model:value="roleForm.roleName"
              :maxlength="30"
              placeholder="请输入角色名称"
            />
          </FormItem>
          <FormItem label="权限字符" required>
            <Input
              v-model:value="roleForm.roleKey"
              :maxlength="100"
              placeholder="请输入权限字符"
            />
          </FormItem>
          <FormItem label="显示顺序">
            <InputNumber
              v-model:value="roleForm.roleSort"
              :min="0"
              :precision="0"
            />
          </FormItem>
          <FormItem label="数据范围">
            <Select
              v-model:value="roleForm.dataScope"
              :options="dataScopeOptions"
            />
          </FormItem>
          <FormItem label="状态">
            <Select
              v-model:value="roleForm.status"
              :options="[
                { label: '正常', value: '0' },
                { label: '停用', value: '1' },
              ]"
            />
          </FormItem>
          <FormItem label="备注">
            <Textarea
              v-model:value="roleForm.remark"
              :maxlength="500"
              :rows="3"
              placeholder="请输入备注"
            />
          </FormItem>
        </div>
        <FormItem class="role-edit-perm" label="菜单权限">
          <RoleMenuTree ref="editTreeRef" :role-id="editingId ?? undefined" />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="permOpen"
    :confirm-loading="permSaving"
    destroy-on-close
    ok-text="保存"
    :title="`权限管理 · ${permRole.roleName || ''}`"
    wrap-class-name="base-modal-lg"
    @ok="submitPerm"
  >
    <RoleMenuTree ref="permTreeRef" :role-id="permRole.roleId" />
  </Modal>

  <Modal
    v-model:open="authUserOpen"
    :confirm-loading="authUserSaving"
    ok-text="提交"
    :title="`分配用户 · ${authUserRole.roleName || ''}`"
    wrap-class-name="base-modal-lg"
    @ok="submitAuthUser"
  >
    <Spin :spinning="authUserLoading">
      <Descriptions bordered :column="3" size="small">
        <DescriptionsItem label="角色名称">
          {{ authUserRole.roleName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="权限字符">
          {{ authUserRole.roleKey || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="已分配">
          {{ authUserSelected.length }} 人
        </DescriptionsItem>
      </Descriptions>
      <div class="auth-user-toolbar">
        <Input
          v-model:value="authUserKeyword"
          allow-clear
          class="auth-user-search"
          placeholder="搜索用户账号 / 名称 / 手机号"
        />
        <span class="auth-user-hint">
          勾选即授权、取消勾选即取消授权,提交时一次性生效
        </span>
      </div>
      <Table
        :columns="authUserColumns"
        :data-source="filteredAuthUsers"
        :pagination="{ pageSize: 8, size: 'small', showSizeChanger: false }"
        :row-selection="{
          selectedRowKeys: authUserSelected,
          onChange: (keys: any[]) => (authUserSelected = keys.map(Number)),
          getCheckboxProps: (record: any) => ({
            disabled: record.userId === 1,
          }),
        }"
        :scroll="{ y: 300 }"
        row-key="userId"
        size="middle"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'allocated'">
            <BaseStatusTag
              :semantic="record.allocated ? 'positive' : 'neutral'"
              :text="record.allocated ? '已分配' : '未分配'"
            />
          </template>
        </template>
      </Table>
    </Spin>
  </Modal>
</template>

<style scoped>
.sub-text {
  color: var(--base-muted);
}

.role-edit-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 0 24px;
  align-items: start;
}

.role-edit-base :deep(.ant-form-item:last-child) {
  margin-bottom: 0;
}

.role-edit-perm {
  margin-bottom: 0;
}

.auth-user-toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin: 14px 0 10px;
}

.auth-user-search {
  width: 280px;
}

.auth-user-hint {
  font-size: 12px;
  color: var(--base-muted);
}
</style>
