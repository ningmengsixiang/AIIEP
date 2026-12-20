<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { TestSearch } from '#/api/demo';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag, toneOfValue } from '@base/ui-kit';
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
  addTestSearchApi,
  deleteTestSearchApi,
  getTestSearchDetailApi,
  getTestSearchListApi,
  updateTestSearchApi,
} from '#/api/demo';
import { getDeptListApi, getUserOptionselectApi } from '#/api/system';
import { listToTree } from '#/utils/tree';

defineOptions({ name: 'DemoSearch' });

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);
const deptTree = ref<any[]>([]);
const userOptions = ref<{ label: string; value: number }[]>([]);

const categoryOptions = [
  { label: '客户服务', value: 'service' },
  { label: '协同事项', value: 'collab' },
  { label: '采购申请', value: 'purchase' },
  { label: '财务事项', value: 'finance' },
];
const levelOptions = [
  { label: '一般', value: '0' },
  { label: '重要', value: '1' },
  { label: '紧急', value: '2' },
];
const statusOptions = [
  { label: '待处理', value: '0' },
  { label: '处理中', value: '1' },
  { label: '已解决', value: '2' },
  { label: '已关闭', value: '3' },
];
const sourceOptions = [
  { label: '门户提交', value: 'portal' },
  { label: '电话受理', value: 'phone' },
  { label: '邮件', value: 'email' },
  { label: '批量导入', value: 'import' },
];
const regionOptions = ['华北', '华东', '华南', '西北'].map((v) => ({
  label: v,
  value: v,
}));
const urgentOptions = [
  { label: '普通', value: '0' },
  { label: '紧急', value: '1' },
];

const categoryValues = categoryOptions.map((o) => o.value);

const statusSemantic: Record<string, BaseSemantic> = {
  '0': 'attention',
  '1': 'info',
  '2': 'positive',
  '3': 'neutral',
};
const levelSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'attention',
  '2': 'risk',
};

function labelOf(options: { label: string; value: string }[], value?: string) {
  return options.find((o) => o.value === value)?.label ?? value ?? '-';
}

onMounted(async () => {
  const [depts, users] = await Promise.all([
    getDeptListApi(),
    getUserOptionselectApi(),
  ]);
  deptTree.value = listToTree(depts, 'deptId', 'parentId');
  userOptions.value = users.map((u) => ({
    label: `${u.nickName}(${u.userName})`,
    value: u.userId,
  }));
});

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入事项编号' },
      fieldName: 'searchKey',
      label: '事项编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入事项主题' },
      fieldName: 'subject',
      label: '事项主题',
    },
    {
      component: 'Select',
      componentProps: {
        options: categoryOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'category',
      label: '事项类别',
    },
    {
      component: 'Select',
      componentProps: {
        options: levelOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'level',
      label: '优先级',
    },
    {
      component: 'Select',
      componentProps: {
        options: statusOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        options: sourceOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'source',
      label: '来源',
    },
    {
      component: 'Select',
      componentProps: {
        options: regionOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'region',
      label: '所属地区',
    },
    {
      component: 'TreeSelect',
      componentProps: {
        treeData: deptTree.value,
        fieldNames: {
          label: 'deptName',
          value: 'deptId',
          children: 'children',
        },
        treeNodeFilterProp: 'deptName',
        showSearch: true,
        allowClear: true,
        placeholder: '请选择部门',
      },
      fieldName: 'deptId',
      label: '所属部门',
    },
    {
      component: 'Select',
      componentProps: {
        options: userOptions.value,
        showSearch: true,
        optionFilterProp: 'label',
        allowClear: true,
        placeholder: '请选择负责人',
      },
      fieldName: 'userId',
      label: '负责人',
    },
    {
      component: 'InputNumber',
      componentProps: { placeholder: '金额下限', min: 0 },
      fieldName: 'amountMin',
      label: '金额下限',
    },
    {
      component: 'InputNumber',
      componentProps: { placeholder: '金额上限', min: 0 },
      fieldName: 'amountMax',
      label: '金额上限',
    },
    {
      component: 'InputNumber',
      componentProps: { placeholder: '评分下限', min: 0, max: 100 },
      fieldName: 'scoreMin',
      label: '评分下限',
    },
    {
      component: 'Select',
      componentProps: {
        options: urgentOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'urgent',
      label: '是否紧急',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入标签' },
      fieldName: 'tags',
      label: '标签',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'createTimeRange',
      label: '创建时间',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'searchKey', title: '事项编号', width: 130 },
    { field: 'subject', title: '事项主题', minWidth: 220 },
    {
      field: 'category',
      title: '类别',
      width: 110,
      slots: { default: 'category' },
    },
    {
      field: 'level',
      title: '优先级',
      width: 90,
      slots: { default: 'level' },
    },
    {
      field: 'status',
      title: '状态',
      width: 100,
      slots: { default: 'status' },
    },
    {
      field: 'source',
      title: '来源',
      width: 100,
      slots: { default: 'source' },
    },
    { field: 'region', title: '地区', width: 80 },
    { field: 'deptName', title: '所属部门', width: 120 },
    { field: 'userName', title: '负责人', width: 100 },
    {
      field: 'amount',
      title: '金额(元)',
      width: 120,
      align: 'right',
      slots: { default: 'amount' },
    },
    { field: 'score', title: '评分', width: 80, align: 'right' },
    {
      field: 'urgent',
      title: '紧急',
      width: 80,
      slots: { default: 'urgent' },
    },
    { field: 'tags', title: '标签', minWidth: 120 },
    { field: 'createByName', title: '创建人', width: 100 },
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
        await getTestSearchListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function money(value?: number) {
  if (value === null || value === undefined) return '-';
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
  });
}

function selectedRows(): TestSearch[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as TestSearch[];
}

function confirmDelete(rows: TestSearch[]) {
  if (rows.length === 0) {
    message.warning('请先勾选要删除的记录');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 条记录?`,
    okType: 'danger',
    title: '删除测试搜索',
    onOk: async () => {
      await deleteTestSearchApi(rows.map((r) => r.id));
      message.success('记录已删除');
      refreshKey.value++;
    },
  });
}

/* ===== 新增/编辑弹窗(md 档,13 字段 2 列) ===== */
const editOpen = ref(false);
const editLoading = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const form = reactive({
  amount: undefined as number | undefined,
  category: undefined as string | undefined,
  deptId: undefined as number | undefined,
  level: '0',
  region: undefined as string | undefined,
  score: undefined as number | undefined,
  searchKey: '',
  source: undefined as string | undefined,
  status: '0',
  subject: '',
  tags: '',
  urgent: '0',
  userId: undefined as number | undefined,
});

const editTitle = computed(() => (editingId.value ? '编辑事项' : '新增事项'));

function openAdd() {
  editingId.value = null;
  Object.assign(form, {
    amount: undefined,
    category: undefined,
    deptId: undefined,
    level: '0',
    region: undefined,
    score: undefined,
    searchKey: `TS${Date.now()}`,
    source: undefined,
    status: '0',
    subject: '',
    tags: '',
    urgent: '0',
    userId: undefined,
  });
  editOpen.value = true;
}

async function openEdit(row: TestSearch) {
  editingId.value = row.id;
  editOpen.value = true;
  editLoading.value = true;
  try {
    const detail = await getTestSearchDetailApi(row.id);
    Object.assign(form, {
      amount: detail?.amount,
      category: detail?.category,
      deptId: detail?.deptId,
      level: detail?.level ?? '0',
      region: detail?.region,
      score: detail?.score,
      searchKey: detail?.searchKey ?? '',
      source: detail?.source,
      status: detail?.status ?? '0',
      subject: detail?.subject ?? '',
      tags: detail?.tags ?? '',
      urgent: detail?.urgent ?? '0',
      userId: detail?.userId,
    });
  } finally {
    editLoading.value = false;
  }
}

async function submitEdit() {
  if (!form.searchKey.trim() || !form.subject.trim()) {
    message.warning('请填写事项编号与事项主题');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      amount: form.amount ?? 0,
      category: form.category,
      deptId: form.deptId,
      level: form.level,
      region: form.region,
      score: form.score ?? 0,
      searchKey: form.searchKey.trim(),
      source: form.source,
      status: form.status,
      subject: form.subject.trim(),
      tags: form.tags,
      urgent: form.urgent,
      userId: form.userId,
    };
    if (editingId.value) {
      await updateTestSearchApi({ ...payload, id: editingId.value });
      message.success('记录已更新');
    } else {
      await addTestSearchApi(payload);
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
      <Button danger @click="confirmDelete(selectedRows())">批量删除</Button>
    </template>

    <template #category="{ row }">
      <BaseStatusTag
        :text="labelOf(categoryOptions, row.category)"
        :tone="toneOfValue(categoryValues, row.category)"
      />
    </template>
    <template #level="{ row }">
      <BaseStatusTag
        :semantic="levelSemantic[row.level] ?? 'neutral'"
        :text="labelOf(levelOptions, row.level)"
      />
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="statusSemantic[row.status] ?? 'neutral'"
        :text="labelOf(statusOptions, row.status)"
      />
    </template>
    <template #source="{ row }">
      <BaseStatusTag :text="labelOf(sourceOptions, row.source)" />
    </template>
    <template #amount="{ row }">{{ money(row.amount) }}</template>
    <template #urgent="{ row }">
      <BaseStatusTag
        :semantic="row.urgent === '1' ? 'risk' : 'neutral'"
        :text="row.urgent === '1' ? '紧急' : '普通'"
      />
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
    wrap-class-name="base-modal-md"
    @ok="submitEdit"
  >
    <Spin :spinning="editLoading">
      <Form layout="vertical">
        <div class="base-form-grid-2">
          <FormItem label="事项编号" required>
            <Input
              v-model:value="form.searchKey"
              :maxlength="64"
              placeholder="请输入事项编号"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="事项主题" required>
            <Input
              v-model:value="form.subject"
              :maxlength="200"
              placeholder="请输入事项主题"
            />
          </FormItem>
          <FormItem label="事项类别">
            <Select
              v-model:value="form.category"
              allow-clear
              :options="categoryOptions"
              placeholder="请选择类别"
            />
          </FormItem>
          <FormItem label="优先级">
            <Select v-model:value="form.level" :options="levelOptions" />
          </FormItem>
          <FormItem label="状态">
            <Select v-model:value="form.status" :options="statusOptions" />
          </FormItem>
          <FormItem label="来源">
            <Select
              v-model:value="form.source"
              allow-clear
              :options="sourceOptions"
              placeholder="请选择来源"
            />
          </FormItem>
          <FormItem label="所属地区">
            <Select
              v-model:value="form.region"
              allow-clear
              :options="regionOptions"
              placeholder="请选择地区"
            />
          </FormItem>
          <FormItem label="是否紧急">
            <Select v-model:value="form.urgent" :options="urgentOptions" />
          </FormItem>
          <FormItem label="所属部门">
            <TreeSelect
              v-model:value="form.deptId"
              allow-clear
              :field-names="{
                label: 'deptName',
                value: 'deptId',
                children: 'children',
              }"
              placeholder="请选择部门"
              show-search
              :tree-data="deptTree"
              tree-node-filter-prop="deptName"
            />
          </FormItem>
          <FormItem label="负责人">
            <Select
              v-model:value="form.userId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="请选择负责人"
              show-search
            />
          </FormItem>
          <FormItem label="金额(元)">
            <InputNumber
              v-model:value="form.amount"
              :min="0"
              :precision="2"
              class="w-full"
              placeholder="请输入金额"
            />
          </FormItem>
          <FormItem label="评分">
            <InputNumber
              v-model:value="form.score"
              :max="100"
              :min="0"
              :precision="0"
              class="w-full"
              placeholder="0-100"
            />
          </FormItem>
          <FormItem label="标签">
            <Input
              v-model:value="form.tags"
              :maxlength="200"
              placeholder="多个标签用逗号分隔"
            />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>
