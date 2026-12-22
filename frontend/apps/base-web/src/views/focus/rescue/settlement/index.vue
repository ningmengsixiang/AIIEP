<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusRescueRecord, FocusSettlement } from '#/api/focus/rescue';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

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
  Textarea,
} from 'ant-design-vue';

import {
  confirmFocusSettlementApi,
  generateFocusSettlementApi,
  getFocusRescueListApi,
  getFocusSettlementListApi,
} from '#/api/focus/rescue';

defineOptions({ name: 'FocusSettlement' });

const STATUS_OPTIONS = [
  { label: '待确认', value: '0' },
  { label: '已确认', value: '1' },
  { label: '已作废', value: '2' },
];
const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'orange',
  '1': 'green',
  '2': 'red',
};

const accessStore = useAccessStore();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canGenerate = computed(() => hasPerm('focus:settlement:generate'));
const canConfirm = computed(() => hasPerm('focus:settlement:confirm'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const rescues = ref<FocusRescueRecord[]>([]);
const settlementRescues = computed(() =>
  rescues.value.filter((r) =>
    ['2', '3', '4', '5', '6'].includes(r.status ?? ''),
  ),
);
const rescueOptions = computed(() =>
  settlementRescues.value.map((r) => ({
    label: `${r.childName || '-'} · ${r.rescueNo || '-'} · ${r.statusLabel || ''}`,
    value: String(r.id),
  })),
);

function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

function defaultPeriod() {
  const d = new Date();
  d.setMonth(d.getMonth() - 1);
  return `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}`;
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: rescueOptions.value,
        optionFilterProp: 'label',
        placeholder: '全部救助对象',
        showSearch: true,
      },
      fieldName: 'rescueId',
      label: '救助对象',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '儿童姓名' },
      fieldName: 'childName',
      label: '儿童',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '如 202612' },
      fieldName: 'period',
      label: '结算周期',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 55 },
    {
      field: 'settlementNo',
      title: '结算单号',
      width: 160,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童 / 救助编号',
      width: 180,
    },
    {
      field: 'period',
      title: '结算周期',
      width: 100,
    },
    {
      field: 'serviceCount',
      title: '服务次数',
      width: 90,
    },
    {
      field: 'totalMinutes',
      title: '总时长',
      width: 100,
    },
    {
      field: 'amount',
      slots: { default: 'amount' },
      title: '结算金额（元）',
      width: 130,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 150,
    },
    {
      field: 'remark',
      title: '备注',
      minWidth: 130,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 110,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusSettlementListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadRescues() {
  const res = await getFocusRescueListApi(
    { currentPage: 1, pageSize: 300 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  rescues.value = res.items ?? [];
}

/* ===== 生成结算 ===== */
const genOpen = ref(false);
const genSubmitting = ref(false);
const genForm = reactive<Record<string, any>>({
  rescueId: undefined,
  period: defaultPeriod(),
  amount: undefined,
  remark: '',
});

function openGenerate() {
  Object.assign(genForm, {
    rescueId: undefined,
    period: defaultPeriod(),
    amount: undefined,
    remark: '',
  });
  genOpen.value = true;
}

async function submitGenerate() {
  if (!genForm.rescueId) {
    message.warning('请选择救助对象');
    return;
  }
  if (!/^\d{6}$/.test(String(genForm.period || ''))) {
    message.warning('结算周期格式为 YYYYMM，如 202612');
    return;
  }
  genSubmitting.value = true;
  try {
    await generateFocusSettlementApi({
      rescueId: Number(genForm.rescueId),
      period: String(genForm.period),
      amount:
        genForm.amount === undefined || genForm.amount === null
          ? undefined
          : Number(genForm.amount),
      remark: genForm.remark || undefined,
    });
    message.success('月度结算单已生成，状态为待确认');
    genOpen.value = false;
    reloadTable();
  } finally {
    genSubmitting.value = false;
  }
}

function handleConfirm(row: FocusSettlement) {
  Modal.confirm({
    title: '确认该月度结算单？',
    content: `${row.childName || ''} · ${row.period || ''} · ${row.amount ?? 0} 元；确认后救助对象进入「已结算」`,
    okText: '确认结算',
    onOk: async () => {
      await confirmFocusSettlementApi(row.id);
      message.success('结算已确认');
      reloadTable();
    },
  });
}

function fmtAmount(value?: number | string) {
  const n = Number(value ?? 0);
  return Number.isFinite(n) ? n.toFixed(2) : '0.00';
}

onMounted(async () => {
  await loadRescues();
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canGenerate" type="primary" @click="openGenerate">
        生成月度结算
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="按救助对象 + 周期生成，需有服务记录；同周期不可重复生成"
        tone="purple"
      />
    </template>
    <template #child="{ row }">
      <div>{{ row.childName || '-' }}</div>
      <div class="st-sub">{{ row.rescueNo || '-' }}</div>
    </template>
    <template #amount="{ row }">
      {{ fmtAmount(row.amount) }}
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || row.status || '-'"
        :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
      <div v-if="(row.unconfirmedCount ?? 0) > 0" class="st-sub">
        含 {{ row.unconfirmedCount }} 条未确认服务
      </div>
    </template>
    <template #action="{ row }">
      <Button
        v-if="canConfirm && row.status === '0'"
        size="small"
        type="link"
        @click="handleConfirm(row)"
      >
        确认结算
      </Button>
      <span v-else class="st-sub">—</span>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="genOpen"
    :confirm-loading="genSubmitting"
    title="生成月度结算"
    ok-text="生成"
    @ok="submitGenerate"
  >
    <Form layout="vertical">
      <FormItem label="救助对象" required>
        <Select
          v-model:value="genForm.rescueId"
          :options="rescueOptions"
          option-filter-prop="label"
          placeholder="选择已备案及之后的救助对象"
          show-search
        />
      </FormItem>
      <FormItem label="结算周期（YYYYMM）" required>
        <Input v-model:value="genForm.period" placeholder="如 202611" />
      </FormItem>
      <FormItem label="结算金额（元）">
        <InputNumber
          v-model:value="genForm.amount"
          :min="0"
          :precision="2"
          placeholder="留空则取系统参数配置金额"
          style="width: 100%"
        />
      </FormItem>
      <FormItem label="备注">
        <Textarea
          v-model:value="genForm.remark"
          :rows="2"
          placeholder="结算说明"
        />
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.st-sub {
  font-size: 12px;
  color: #8c8c8c;
}
</style>
