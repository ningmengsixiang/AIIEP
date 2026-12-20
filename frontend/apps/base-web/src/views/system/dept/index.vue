<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysDept, UserPickerUser } from '#/api/system';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
} from 'ant-design-vue';

import {
  addDeptApi,
  assignUserDeptApi,
  deleteDeptApi,
  deleteDeptBatchApi,
  getDeptListApi,
  updateDeptApi,
} from '#/api/system';
import UserPickerModal from '#/components/UserPickerModal.vue';

defineOptions({ name: 'SystemDept' });

const tablePageRef = ref();
const refreshKey = ref(0);
const deptOptions = ref<SysDept[]>([]);

function getSelectedDepts(): SysDept[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as SysDept[];
}

function confirmBatchDeleteDept() {
  const rows = getSelectedDepts();
  if (rows.length === 0) {
    message.warning('请先勾选要删除的部门');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 个部门?勾选的子部门将一并删除,未勾选的下级部门或部门下存在用户时会导致删除失败`,
    okType: 'danger',
    title: '批量删除部门',
    onOk: async () => {
      await deleteDeptBatchApi(rows.map((r) => r.deptId));
      message.success('选中的部门已删除');
      await loadDeptOptions();
      refreshKey.value++;
    },
  });
}

const userPickerRef = ref<InstanceType<typeof UserPickerModal>>();
const pickerDept = ref<null | SysDept>(null);

function openAssignUser(row: SysDept) {
  pickerDept.value = row;
  userPickerRef.value?.show();
}

async function onPickDeptUsers(users: UserPickerUser[]) {
  const dept = pickerDept.value;
  if (!dept) return;
  const picked = users.filter((u) => u.userId !== 1);
  if (picked.length < users.length) {
    message.info('已忽略超级管理员账号');
  }
  if (picked.length === 0) return;
  await assignUserDeptApi(
    dept.deptId,
    picked.map((u) => u.userId),
  );
  message.success(`已将 ${picked.length} 个用户调入「${dept.deptName ?? ''}」`);
  await loadDeptOptions();
  refreshKey.value++;
}

async function loadDeptOptions() {
  deptOptions.value = await getDeptListApi();
}

onMounted(loadDeptOptions);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入部门名称' },
      fieldName: 'deptName',
      label: '部门名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入负责人' },
      fieldName: 'leader',
      label: '负责人',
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
  checkboxConfig: { checkMethod: ({ row }: any) => row.deptId !== 100 },
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'deptName', title: '部门名称', minWidth: 220 },
    { field: 'leader', title: '负责人', width: 110 },
    { field: 'phone', title: '联系电话', width: 140 },
    { field: 'email', title: '邮箱', minWidth: 170 },
    { field: 'orderNum', title: '排序', width: 70 },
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
      width: 210,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: { enabled: false },
  proxyConfig: {
    ajax: {
      query: async (_params, formValues) => {
        const items = await getDeptListApi({
          deptName: formValues?.deptName || undefined,
          leader: formValues?.leader || undefined,
          status: formValues?.status || undefined,
        });
        return { items, total: items.length };
      },
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function confirmDeleteDept(row: SysDept) {
  Modal.confirm({
    content: `确认删除部门「${row.deptName}»?存在子部门或已分配用户时不可删除`,
    okType: 'danger',
    title: '删除部门',
    onOk: async () => {
      await deleteDeptApi(row.deptId);
      message.success('部门已删除');
      refreshKey.value++;
    },
  });
}

const modalOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const deptForm = reactive({
  deptName: '',
  email: '',
  leader: '',
  orderNum: 0,
  parentId: undefined as number | undefined,
  phone: '',
  status: '0',
});

const parentOptions = computed(() =>
  deptOptions.value
    .filter((d) => d.deptId !== editingId.value)
    .map((d) => ({ label: d.deptName ?? '', value: d.deptId })),
);

function openCreate() {
  editingId.value = null;
  deptForm.deptName = '';
  deptForm.parentId =
    deptOptions.value.find((d) => d.parentId === 0)?.deptId ??
    deptOptions.value[0]?.deptId;
  deptForm.orderNum = 0;
  deptForm.leader = '';
  deptForm.phone = '';
  deptForm.email = '';
  deptForm.status = '0';
  modalOpen.value = true;
}

function openEdit(row: SysDept) {
  editingId.value = row.deptId;
  deptForm.deptName = row.deptName ?? '';
  deptForm.parentId = row.parentId;
  deptForm.orderNum = row.orderNum ?? 0;
  deptForm.leader = row.leader ?? '';
  deptForm.phone = row.phone ?? '';
  deptForm.email = row.email ?? '';
  deptForm.status = row.status ?? '0';
  modalOpen.value = true;
}

async function submitDept() {
  if (!deptForm.deptName.trim()) {
    message.warning('请填写部门名称');
    return;
  }
  if (!deptForm.parentId) {
    message.warning('请选择上级部门');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      deptName: deptForm.deptName.trim(),
      parentId: deptForm.parentId,
      orderNum: deptForm.orderNum ?? 0,
      leader: deptForm.leader.trim(),
      phone: deptForm.phone.trim(),
      email: deptForm.email.trim(),
      status: deptForm.status,
    };
    if (editingId.value) {
      await updateDeptApi({ deptId: editingId.value, ...payload });
      message.success('部门已更新');
    } else {
      await addDeptApi(payload);
      message.success('部门已新增');
    }
    modalOpen.value = false;
    await loadDeptOptions();
    refreshKey.value++;
  } finally {
    saving.value = false;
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
      <Button type="primary" @click="openCreate">新增部门</Button>
      <Button danger @click="confirmBatchDeleteDept">批量删除</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :text="row.status === '0' ? '正常' : '停用'" />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="openAssignUser(row)">
        分配用户
      </Button>
      <Button danger size="small" type="link" @click="confirmDeleteDept(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <UserPickerModal
    ref="userPickerRef"
    multiple
    :title="`分配用户 · ${pickerDept?.deptName ?? ''}`"
    @confirm="onPickDeptUsers"
  />

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? `编辑部门 · ${deptForm.deptName}` : '新增部门'"
    wrap-class-name="base-modal-md"
    @ok="submitDept"
  >
    <Form layout="vertical">
      <div class="base-form-grid-2">
        <FormItem label="上级部门" required>
          <Select
            v-model:value="deptForm.parentId"
            :options="parentOptions"
            option-filter-prop="label"
            placeholder="请选择上级部门"
            show-search
          />
        </FormItem>
        <FormItem label="部门名称" required>
          <Input
            v-model:value="deptForm.deptName"
            :maxlength="30"
            placeholder="请输入部门名称"
          />
        </FormItem>
        <FormItem label="显示排序">
          <InputNumber
            v-model:value="deptForm.orderNum"
            :min="0"
            :precision="0"
          />
        </FormItem>
        <FormItem label="负责人">
          <Input
            v-model:value="deptForm.leader"
            :maxlength="20"
            placeholder="请输入负责人"
          />
        </FormItem>
        <FormItem label="联系电话">
          <Input
            v-model:value="deptForm.phone"
            :maxlength="11"
            placeholder="请输入联系电话"
          />
        </FormItem>
        <FormItem label="邮箱">
          <Input
            v-model:value="deptForm.email"
            :maxlength="50"
            placeholder="请输入邮箱"
          />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="deptForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
