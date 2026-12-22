<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusRescueRecord,
  FocusServiceLog,
  FocusServiceSummary,
} from '#/api/focus/rescue';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Form,
  FormItem,
  InputNumber,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  addFocusServiceLogApi,
  confirmFocusServiceLogApi,
  getFocusRescueListApi,
  getFocusServiceLogListApi,
  getFocusServiceLogSummaryApi,
  updateFocusServiceLogApi,
} from '#/api/focus/rescue';

defineOptions({ name: 'FocusServiceLog' });

const CONFIRM_OPTIONS = [
  { label: '已确认', value: '1' },
  { label: '未确认', value: '0' },
];
const CONFIRM_TONES: Record<string, BaseTone> = {
  '0': 'orange',
  '1': 'green',
};
const SERVICE_ITEMS = [
  { label: '一对一康复训练', value: '一对一康复训练' },
  { label: '小组社交训练', value: '小组社交训练' },
  { label: '家长指导', value: '家长指导' },
  { label: '评估与计划制定', value: '评估与计划制定' },
  { label: '其他', value: '其他' },
];

const route = useRoute();
const accessStore = useAccessStore();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canAdd = computed(() => hasPerm('focus:serviceLog:add'));
const canEdit = computed(() => hasPerm('focus:serviceLog:edit'));
const canConfirm = computed(() => hasPerm('focus:serviceLog:confirm'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const rescues = ref<FocusRescueRecord[]>([]);
const activeRescueId = ref<string | undefined>(
  route.query.rescueId ? String(route.query.rescueId) : undefined,
);
const summary = ref<FocusServiceSummary>();

const rescueOptions = computed(() =>
  rescues.value.map((r) => ({
    label: `${r.childName || '-'} · ${r.rescueNo || '-'} · ${r.statusLabel || ''}`,
    value: String(r.id),
  })),
);
const serviceableRescues = computed(() =>
  rescues.value.filter((r) => ['2', '3'].includes(r.status ?? '')),
);
const serviceableOptions = computed(() =>
  serviceableRescues.value.map((r) => ({
    label: `${r.childName || '-'} · ${r.rescueNo || '-'} · ${r.statusLabel || ''}`,
    value: String(r.id),
  })),
);

function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

async function loadSummary() {
  if (!activeRescueId.value) {
    summary.value = undefined;
    return;
  }
  try {
    summary.value = await getFocusServiceLogSummaryApi(activeRescueId.value);
  } catch {
    summary.value = undefined;
  }
}

function currentPeriod() {
  const d = new Date();
  return `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}`;
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        onChange: (value: any) => {
          activeRescueId.value = value ? String(value) : undefined;
          loadSummary();
        },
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
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: SERVICE_ITEMS,
        placeholder: '全部服务项目',
      },
      fieldName: 'serviceItem',
      label: '服务项目',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: CONFIRM_OPTIONS,
        placeholder: '全部确认状态',
      },
      fieldName: 'guardianConfirmed',
      label: '监护人确认',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '服务日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 55 },
    {
      field: 'serviceDate',
      title: '服务日期',
      width: 110,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童 / 救助编号',
      width: 180,
    },
    {
      field: 'serviceItem',
      title: '服务项目',
      minWidth: 150,
    },
    {
      field: 'durationMin',
      slots: { default: 'duration' },
      title: '时长',
      width: 90,
    },
    {
      field: 'implementerName',
      title: '实施人',
      width: 100,
    },
    {
      field: 'guardianConfirmed',
      slots: { default: 'confirmed' },
      title: '监护人确认',
      width: 145,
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
      width: 160,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) => {
        const query: Record<string, any> = {
          ...values,
          rescueId: activeRescueId.value,
        };
        return await getFocusServiceLogListApi(page, query);
      },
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

/* ===== 新增 / 编辑 ===== */
const modalOpen = ref(false);
const modalMode = ref<'add' | 'edit'>('add');
const submitting = ref(false);
const form = reactive<Record<string, any>>({
  id: undefined,
  rescueId: undefined,
  serviceDate: new Date().toISOString().slice(0, 10),
  serviceItem: '一对一康复训练',
  durationMin: 60,
  remark: '',
});

function openAdd() {
  modalMode.value = 'add';
  Object.assign(form, {
    id: undefined,
    rescueId: activeRescueId.value,
    serviceDate: new Date().toISOString().slice(0, 10),
    serviceItem: '一对一康复训练',
    durationMin: 60,
    remark: '',
  });
  modalOpen.value = true;
}

function openEdit(row: FocusServiceLog) {
  if (row.guardianConfirmed === '1') {
    message.warning('已确认的服务记录不可修改');
    return;
  }
  modalMode.value = 'edit';
  Object.assign(form, {
    id: row.id,
    rescueId: String(row.rescueId ?? ''),
    serviceDate: row.serviceDate ?? '',
    serviceItem: row.serviceItem ?? '一对一康复训练',
    durationMin: row.durationMin ?? 60,
    remark: row.remark ?? '',
  });
  modalOpen.value = true;
}

async function submitForm() {
  if (!form.rescueId) {
    message.warning('请选择救助对象');
    return;
  }
  if (!form.serviceDate) {
    message.warning('请选择服务日期');
    return;
  }
  if (!form.serviceItem) {
    message.warning('请填写服务项目');
    return;
  }
  if (!form.durationMin || Number(form.durationMin) < 1) {
    message.warning('服务时长需在 1–480 分钟之间');
    return;
  }
  submitting.value = true;
  try {
    const payload = {
      ...form,
      rescueId: Number(form.rescueId),
      durationMin: Number(form.durationMin),
    };
    if (modalMode.value === 'add') {
      await addFocusServiceLogApi(payload);
      message.success('服务记录已新增');
    } else {
      await updateFocusServiceLogApi(payload);
      message.success('服务记录已更新');
    }
    modalOpen.value = false;
    reloadTable();
    await loadRescues();
    await loadSummary();
  } finally {
    submitting.value = false;
  }
}

async function handleConfirm(row: FocusServiceLog) {
  Modal.confirm({
    title: '确认监护人已确认本服务记录？',
    content: `${row.childName || ''} · ${row.serviceDate || ''} · ${row.serviceItem || ''}`,
    okText: '确认',
    onOk: async () => {
      await confirmFocusServiceLogApi(row.id);
      message.success('已标记监护人确认');
      reloadTable();
      await loadSummary();
    },
  });
}

onMounted(async () => {
  await loadRescues();
  if (activeRescueId.value) {
    await loadSummary();
  }
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="openAdd">
        新增服务记录
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        v-if="summary"
        :text="`${summary.period || currentPeriod()} 汇总：${summary.serviceCount ?? 0} 次 / ${summary.totalMinutes ?? 0} 分钟，待确认 ${summary.unconfirmedCount ?? 0} 条`"
        :tone="(summary.unconfirmedCount ?? 0) > 0 ? 'orange' : 'green'"
      />
      <BaseStatusTag
        v-else
        text="首次录入服务记录后救助对象自动进入「服务中」；已确认记录不可修改"
        tone="purple"
      />
    </template>
    <template #child="{ row }">
      <div>{{ row.childName || '-' }}</div>
      <div class="sl-sub">{{ row.rescueNo || '-' }}</div>
    </template>
    <template #duration="{ row }"> {{ row.durationMin ?? 0 }} 分钟 </template>
    <template #confirmed="{ row }">
      <BaseStatusTag
        :text="row.guardianConfirmed === '1' ? '已确认' : '待确认'"
        :tone="CONFIRM_TONES[row.guardianConfirmed ?? '0'] ?? 'orange'"
      />
      <div v-if="row.confirmTime" class="sl-sub">
        {{ String(row.confirmTime).replace('T', ' ').slice(0, 16) }}
      </div>
    </template>
    <template #action="{ row }">
      <Button
        v-if="canEdit && row.guardianConfirmed !== '1'"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canConfirm && row.guardianConfirmed !== '1'"
        size="small"
        type="link"
        @click="handleConfirm(row)"
      >
        确认
      </Button>
      <span v-if="row.guardianConfirmed === '1'" class="sl-sub">已确认</span>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="submitting"
    :title="modalMode === 'add' ? '新增服务记录' : '编辑服务记录'"
    ok-text="保存"
    @ok="submitForm"
  >
    <Form layout="vertical">
      <FormItem label="救助对象" required>
        <Select
          v-model:value="form.rescueId"
          :disabled="modalMode === 'edit'"
          :options="modalMode === 'edit' ? rescueOptions : serviceableOptions"
          option-filter-prop="label"
          placeholder="仅已备案 / 服务中的救助对象可录入"
          show-search
        />
      </FormItem>
      <FormItem label="服务日期" required>
        <DatePicker
          v-model:value="form.serviceDate"
          :disabled-date="(d: any) => d && d.valueOf() > Date.now()"
          format="YYYY-MM-DD"
          style="width: 100%"
          value-format="YYYY-MM-DD"
        />
      </FormItem>
      <FormItem label="服务项目" required>
        <Select
          v-model:value="form.serviceItem"
          :options="SERVICE_ITEMS"
          option-filter-prop="label"
          show-search
        />
      </FormItem>
      <FormItem label="服务时长（分钟）" required>
        <InputNumber
          v-model:value="form.durationMin"
          :max="480"
          :min="1"
          style="width: 100%"
        />
      </FormItem>
      <FormItem label="备注">
        <Textarea
          v-model:value="form.remark"
          :rows="2"
          placeholder="服务内容说明"
        />
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.sl-sub {
  font-size: 12px;
  color: #8c8c8c;
}

.sl-warn {
  color: #d46b08;
}

.sl-summary {
  margin-bottom: 12px;
}
</style>
