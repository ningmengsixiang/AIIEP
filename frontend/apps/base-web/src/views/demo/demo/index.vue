<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { TestDemo } from '#/api/demo';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  TreeSelect,
} from 'ant-design-vue';

import {
  addTestDemoApi,
  deleteTestDemoApi,
  getTestDemoDetailApi,
  getTestDemoListApi,
  updateTestDemoApi,
} from '#/api/demo';
import { getDeptListApi, getUserOptionselectApi } from '#/api/system';
import { downloadFile } from '#/utils/download';
import { listToTree } from '#/utils/tree';

defineOptions({ name: 'DemoDemo' });

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);
const deptTree = ref<any[]>([]);
const userOptions = ref<{ label: string; value: number }[]>([]);

onMounted(async () => {
  const [depts, users] = await Promise.all([
    getDeptListApi(),
    getUserOptionselectApi(),
  ]);
  deptTree.value = listToTree(depts, 'deptId', 'parentId').map((d) => ({
    ...d,
    label: d.deptName,
    value: d.deptId,
  }));
  userOptions.value = users.map((u) => ({
    label: `${u.nickName}(${u.userName})`,
    value: u.userId,
  }));
});

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入key键' },
      fieldName: 'testKey',
      label: 'key键',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入值' },
      fieldName: 'value',
      label: '值',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'testKey', title: 'key键', minWidth: 140 },
    { field: 'value', title: '值', minWidth: 140 },
    { field: 'orderNum', title: '排序号', width: 90 },
    { field: 'createByName', title: '创建人', width: 120 },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 130,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getTestDemoListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function selectedRows(): TestDemo[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as TestDemo[];
}

function confirmDelete(rows: TestDemo[]) {
  if (rows.length === 0) {
    message.warning('请先勾选要删除的记录');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 条记录?`,
    okType: 'danger',
    title: '删除测试单表',
    onOk: async () => {
      await deleteTestDemoApi(rows.map((r) => r.id));
      message.success('记录已删除');
      refreshKey.value++;
    },
  });
}

async function exportList() {
  const values = (await tablePageRef.value?.searchFormApi?.getValues()) ?? {};
  await downloadFile('/demo/demo/export', '测试单表.xlsx', {
    method: 'POST',
    params: {
      testKey: values.testKey || undefined,
      value: values.value || undefined,
    },
  });
  message.success('导出已开始下载');
}

/* ===== 新增/编辑弹窗(sm 档,5 字段 1 列) ===== */
const editOpen = ref(false);
const editLoading = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const form = reactive({
  deptId: undefined as number | undefined,
  orderNum: 0,
  testKey: '',
  userId: undefined as number | undefined,
  value: '',
  version: undefined as number | undefined,
});

const editTitle = computed(() =>
  editingId.value ? '编辑测试单表' : '新增测试单表',
);

function openAdd() {
  editingId.value = null;
  Object.assign(form, {
    deptId: undefined,
    orderNum: 0,
    testKey: '',
    userId: undefined,
    value: '',
    version: undefined,
  });
  editOpen.value = true;
}

async function openEdit(row: TestDemo) {
  editingId.value = row.id;
  editOpen.value = true;
  editLoading.value = true;
  try {
    const detail = await getTestDemoDetailApi(row.id);
    Object.assign(form, {
      deptId: detail?.deptId,
      orderNum: detail?.orderNum ?? 0,
      testKey: detail?.testKey ?? '',
      userId: detail?.userId,
      value: detail?.value ?? '',
      version: detail?.version,
    });
  } finally {
    editLoading.value = false;
  }
}

async function submitEdit() {
  if (!form.testKey.trim() || !form.value.trim()) {
    message.warning('请填写key键与值');
    return;
  }
  if (!form.deptId || !form.userId) {
    message.warning('请选择部门与用户');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      deptId: form.deptId,
      orderNum: form.orderNum,
      testKey: form.testKey.trim(),
      userId: form.userId,
      value: form.value.trim(),
    };
    if (editingId.value) {
      await updateTestDemoApi({
        ...payload,
        id: editingId.value,
        version: form.version,
      });
      message.success('记录已更新');
    } else {
      await addTestDemoApi(payload);
      message.success('记录已新增');
    }
    editOpen.value = false;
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
      <Button type="primary" @click="openAdd">新增</Button>
      <Button @click="exportList">导出</Button>
      <Button danger @click="confirmDelete(selectedRows())">批量删除</Button>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button danger size="small" type="link" @click="confirmDelete([row])">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editTitle"
    wrap-class-name="base-modal-sm"
    @ok="submitEdit"
  >
    <Spin :spinning="editLoading">
      <Form layout="vertical">
        <div class="base-form-grid-1">
          <FormItem label="key键" required>
            <Input
              v-model:value="form.testKey"
              :maxlength="255"
              placeholder="请输入key键"
            />
          </FormItem>
          <FormItem label="值" required>
            <Input
              v-model:value="form.value"
              :maxlength="255"
              placeholder="请输入值"
            />
          </FormItem>
          <FormItem label="归属部门" required>
            <TreeSelect
              v-model:value="form.deptId"
              allow-clear
              :field-names="{
                label: 'deptName',
                value: 'deptId',
                children: 'children',
              }"
              placeholder="请选择归属部门"
              show-search
              :tree-data="deptTree"
              tree-node-filter-prop="deptName"
            />
          </FormItem>
          <FormItem label="用户" required>
            <Select
              v-model:value="form.userId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="请选择用户"
              show-search
            />
          </FormItem>
          <FormItem label="排序号" required>
            <InputNumber
              v-model:value="form.orderNum"
              :min="0"
              :precision="0"
            />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>
