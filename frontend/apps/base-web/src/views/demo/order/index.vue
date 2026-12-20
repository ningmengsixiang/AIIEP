<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { TestOrder } from '#/api/demo';

import { computed, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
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
  addTestOrderApi,
  deleteTestOrderApi,
  getTestOrderDetailApi,
  getTestOrderListApi,
  updateTestOrderApi,
} from '#/api/demo';

defineOptions({ name: 'DemoOrder' });

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);

const statusOptions = [
  { label: '待确认', value: '0' },
  { label: '处理中', value: '1' },
  { label: '已完成', value: '2' },
  { label: '已取消', value: '3' },
];
const statusSemantic: Record<string, BaseSemantic> = {
  '0': 'attention',
  '1': 'info',
  '2': 'positive',
  '3': 'neutral',
};

function statusLabel(value?: string) {
  return statusOptions.find((o) => o.value === value)?.label ?? value ?? '-';
}

function money(value?: number) {
  if (value === null || value === undefined) return '-';
  return `¥ ${Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
  })}`;
}

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入订单编号' },
      fieldName: 'orderNo',
      label: '订单编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入订单标题' },
      fieldName: 'title',
      label: '订单标题',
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
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'orderDateRange',
      label: '下单日期',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'title',
      minWidth: 200,
      slots: { default: 'title' },
      title: '订单标题',
    },
    { field: 'orderNo', title: '订单编号', width: 130 },
    { field: 'supplier', title: '供应商', minWidth: 130 },
    { field: 'orderDate', title: '下单日期', width: 110 },
    {
      field: 'status',
      title: '状态',
      width: 100,
      slots: { default: 'status' },
    },
    {
      field: 'totalAmount',
      title: '订单总额',
      width: 140,
      align: 'right',
      slots: { default: 'totalAmount' },
    },
    { field: 'remark', title: '备注', minWidth: 180 },
    { field: 'createByName', title: '创建人', width: 100 },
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
        await getTestOrderListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function selectedRows(): TestOrder[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as TestOrder[];
}

function confirmDelete(rows: TestOrder[]) {
  if (rows.length === 0) {
    message.warning('请先勾选要删除的记录');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 张订单?其明细将一并删除。`,
    okType: 'danger',
    title: '删除订单',
    onOk: async () => {
      await deleteTestOrderApi(rows.map((r) => r.id));
      message.success('订单已删除');
      refreshKey.value++;
    },
  });
}

/* ===== 详情弹窗(md 档,描述列表 + 明细表格) ===== */
const detailOpen = ref(false);
const detailLoading = ref(false);
const detail = ref<null | TestOrder>(null);

async function openDetail(row: TestOrder) {
  detailOpen.value = true;
  detailLoading.value = true;
  detail.value = null;
  try {
    detail.value = (await getTestOrderDetailApi(row.id)) ?? null;
  } finally {
    detailLoading.value = false;
  }
}

/* ===== 新增/编辑弹窗(md 档,主表 + 可编辑明细) ===== */
interface EditingItem {
  key: number;
  price?: number;
  productName: string;
  quantity?: number;
  spec: string;
}

let itemKeySeed = 1;

const editOpen = ref(false);
const editLoading = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const form = reactive({
  items: [] as EditingItem[],
  orderDate: undefined as string | undefined,
  orderNo: '',
  remark: '',
  status: '0',
  supplier: '',
  title: '',
});

const editTitle = computed(() => (editingId.value ? '编辑订单' : '新增订单'));

const editTotal = computed(() =>
  form.items.reduce(
    (sum, item) => sum + (item.quantity ?? 0) * (item.price ?? 0),
    0,
  ),
);

function addItem() {
  form.items.push({
    key: itemKeySeed++,
    price: undefined,
    productName: '',
    quantity: 1,
    spec: '',
  });
}

function removeItem(index: number) {
  form.items.splice(index, 1);
}

function openAdd() {
  editingId.value = null;
  Object.assign(form, {
    items: [],
    orderDate: new Date().toISOString().slice(0, 10),
    orderNo: `PO${Date.now()}`,
    remark: '',
    status: '0',
    supplier: '',
    title: '',
  });
  addItem();
  editOpen.value = true;
}

async function openEdit(row: TestOrder) {
  editingId.value = row.id;
  editOpen.value = true;
  editLoading.value = true;
  try {
    const order = (await getTestOrderDetailApi(row.id)) ?? null;
    Object.assign(form, {
      items: (order?.items ?? []).map((item) => ({
        key: itemKeySeed++,
        price: item.price,
        productName: item.productName,
        quantity: item.quantity,
        spec: item.spec ?? '',
      })),
      orderDate: order?.orderDate,
      orderNo: order?.orderNo ?? '',
      remark: order?.remark ?? '',
      status: order?.status ?? '0',
      supplier: order?.supplier ?? '',
      title: order?.title ?? '',
    });
    if (form.items.length === 0) addItem();
  } finally {
    editLoading.value = false;
  }
}

async function submitEdit() {
  if (!form.orderNo.trim() || !form.title.trim()) {
    message.warning('请填写订单编号与订单标题');
    return;
  }
  if (!form.orderDate) {
    message.warning('请选择下单日期');
    return;
  }
  if (form.items.length === 0) {
    message.warning('请至少添加一条订单明细');
    return;
  }
  for (const [index, item] of form.items.entries()) {
    if (!item.productName.trim()) {
      message.warning(`第 ${index + 1} 行商品名称不能为空`);
      return;
    }
    if (!item.quantity || item.quantity <= 0) {
      message.warning(`第 ${index + 1} 行数量必须大于 0`);
      return;
    }
    if (item.price === undefined || item.price === null || item.price < 0) {
      message.warning(`第 ${index + 1} 行单价不能小于 0`);
      return;
    }
  }
  saving.value = true;
  try {
    const payload = {
      items: form.items.map((item) => ({
        price: item.price,
        productName: item.productName.trim(),
        quantity: item.quantity,
        spec: item.spec,
      })),
      orderDate: form.orderDate,
      orderNo: form.orderNo.trim(),
      remark: form.remark,
      status: form.status,
      supplier: form.supplier,
      title: form.title.trim(),
    };
    if (editingId.value) {
      await updateTestOrderApi({ ...payload, id: editingId.value });
      message.success('订单已更新');
    } else {
      await addTestOrderApi(payload);
      message.success('订单已新增');
    }
    editOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

const itemColumns = [
  {
    dataIndex: 'productName',
    key: 'productName',
    title: '商品名称',
    width: 180,
  },
  { dataIndex: 'spec', key: 'spec', title: '规格型号', width: 200 },
  { dataIndex: 'quantity', key: 'quantity', title: '数量', width: 90 },
  { dataIndex: 'price', key: 'price', title: '单价', width: 120 },
  {
    align: 'right' as const,
    dataIndex: 'amount',
    key: 'amount',
    title: '金额',
    width: 110,
  },
  { key: 'op', title: '操作', width: 60 },
];

const detailItemColumns = [
  { dataIndex: 'productName', key: 'productName', title: '商品名称' },
  { dataIndex: 'spec', key: 'spec', title: '规格型号' },
  { dataIndex: 'quantity', key: 'quantity', title: '数量', width: 80 },
  {
    dataIndex: 'price',
    key: 'price',
    title: '单价',
    width: 110,
    align: 'right' as const,
  },
  {
    dataIndex: 'amount',
    key: 'amount',
    title: '金额',
    width: 110,
    align: 'right' as const,
  },
];
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openAdd">新增订单</Button>
      <Button danger @click="confirmDelete(selectedRows())">批量删除</Button>
    </template>

    <template #title="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">
        {{ row.title }}
      </Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="statusSemantic[row.status] ?? 'neutral'"
        :text="statusLabel(row.status)"
      />
    </template>
    <template #totalAmount="{ row }">{{ money(row.totalAmount) }}</template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button danger size="small" type="link" @click="confirmDelete([row])">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    :title="detail ? `订单详情 · ${detail.orderNo}` : '订单详情'"
    wrap-class-name="base-modal-md"
  >
    <Spin :spinning="detailLoading">
      <template v-if="detail">
        <Descriptions bordered :column="2" size="small">
          <DescriptionsItem label="订单编号">
            {{ detail.orderNo }}
          </DescriptionsItem>
          <DescriptionsItem label="状态">
            <BaseStatusTag
              :semantic="statusSemantic[detail.status ?? '0'] ?? 'neutral'"
              :text="statusLabel(detail.status)"
            />
          </DescriptionsItem>
          <DescriptionsItem label="订单标题" :span="2">
            {{ detail.title }}
          </DescriptionsItem>
          <DescriptionsItem label="供应商">
            {{ detail.supplier || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="下单日期">
            {{ detail.orderDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="订单总额">
            {{ money(detail.totalAmount) }}
          </DescriptionsItem>
          <DescriptionsItem label="创建人">
            {{ detail.createByName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="备注" :span="2">
            {{ detail.remark || '-' }}
          </DescriptionsItem>
        </Descriptions>

        <div class="mt-4 mb-2 font-medium">订单明细</div>
        <Table
          :columns="detailItemColumns"
          :data-source="detail.items ?? []"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'amount'">
              {{ money(record.amount) }}
            </template>
            <template v-else-if="column.key === 'price'">
              {{ money(record.price) }}
            </template>
          </template>
        </Table>
      </template>
    </Spin>
  </Modal>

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
          <FormItem label="订单编号" required>
            <Input v-model:value="form.orderNo" :maxlength="32" />
          </FormItem>
          <FormItem class="base-col-span-full" label="订单标题" required>
            <Input v-model:value="form.title" :maxlength="128" />
          </FormItem>
          <FormItem label="供应商">
            <Input v-model:value="form.supplier" :maxlength="128" />
          </FormItem>
          <FormItem label="下单日期" required>
            <DatePicker
              v-model:value="form.orderDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="状态" required>
            <Select v-model:value="form.status" :options="statusOptions" />
          </FormItem>
          <FormItem class="base-col-span-full" label="备注">
            <Textarea v-model:value="form.remark" :maxlength="500" :rows="2" />
          </FormItem>
        </div>

        <div class="mt-2 mb-2 flex items-center justify-between">
          <span class="font-medium">订单明细</span>
          <Button size="small" type="primary" ghost @click="addItem">
            添加明细
          </Button>
        </div>
        <Table
          :columns="itemColumns"
          :data-source="form.items"
          :pagination="false"
          row-key="key"
          size="small"
        >
          <template #bodyCell="{ column, index, record }">
            <template v-if="column.key === 'productName'">
              <Input
                v-model:value="record.productName"
                :maxlength="128"
                placeholder="商品名称"
                size="small"
              />
            </template>
            <template v-else-if="column.key === 'spec'">
              <Input
                v-model:value="record.spec"
                :maxlength="200"
                placeholder="规格型号"
                size="small"
              />
            </template>
            <template v-else-if="column.key === 'quantity'">
              <InputNumber
                v-model:value="record.quantity"
                :min="1"
                :precision="0"
                class="w-full"
                size="small"
              />
            </template>
            <template v-else-if="column.key === 'price'">
              <InputNumber
                v-model:value="record.price"
                :min="0"
                :precision="2"
                class="w-full"
                size="small"
              />
            </template>
            <template v-else-if="column.key === 'amount'">
              {{ money((record.quantity ?? 0) * (record.price ?? 0)) }}
            </template>
            <template v-else-if="column.key === 'op'">
              <Button
                danger
                size="small"
                type="link"
                @click="removeItem(index)"
              >
                删除
              </Button>
            </template>
          </template>
        </Table>
        <div class="mt-3 text-right">
          合计:<span class="ml-2 text-lg font-semibold">{{
            money(editTotal)
          }}</span>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>
