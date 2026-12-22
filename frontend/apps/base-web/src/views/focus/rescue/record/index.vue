<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type { FocusRescueRecord } from '#/api/focus/rescue';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';

import { useAccessStore } from '@vben/stores';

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
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  addFocusRescueApi,
  auditFocusRescueApi,
  getFocusRescueDetailApi,
  getFocusRescueListApi,
  updateFocusRescueApi,
} from '#/api/focus/rescue';

defineOptions({ name: 'FocusRescueRecord' });

const STATUS_OPTIONS = [
  { label: '待申请', value: '0' },
  { label: '审核中', value: '1' },
  { label: '已备案', value: '2' },
  { label: '服务中', value: '3' },
  { label: '待结算', value: '4' },
  { label: '已结算', value: '5' },
  { label: '已到期', value: '6' },
  { label: '已作废', value: '7' },
];
const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'orange',
  '1': 'amber',
  '2': 'blue',
  '3': 'teal',
  '4': 'purple',
  '5': 'green',
  '6': 'red',
  '7': 'red',
};
const TYPE_OPTIONS = [
  { label: '0-6岁定点机构康复', value: '1' },
  { label: '7岁以上社区康复', value: '2' },
  { label: '7岁以上定点机构康复', value: '3' },
  { label: '视力残疾康复', value: '4' },
];
const EDITABLE = new Set(['0', '1', '2', '3', '6']);

const route = useRoute();
const accessStore = useAccessStore();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canAdd = computed(() => hasPerm('focus:rescue:add'));
const canEdit = computed(() => hasPerm('focus:rescue:edit'));
const canAudit = computed(() => hasPerm('focus:rescue:audit'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const children = ref<FocusChild[]>([]);
const childOptions = computed(() =>
  children.value.map((c) => ({
    label: `${c.name ?? '未命名'}${c.childNo ? ` · ${c.childNo}` : ''}`,
    value: String(c.id),
  })),
);

function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: childOptions.value,
        optionFilterProp: 'label',
        placeholder: '全部儿童',
        showSearch: true,
      },
      fieldName: 'childId',
      label: '儿童',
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
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: TYPE_OPTIONS,
        placeholder: '全部类型',
      },
      fieldName: 'rescueType',
      label: '救助类型',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '救助编号' },
      fieldName: 'rescueNo',
      label: '救助编号',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 55 },
    {
      field: 'rescueNo',
      slots: { default: 'rescue' },
      title: '救助编号',
      width: 165,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童',
      width: 150,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 140,
    },
    {
      field: 'rescueTypeLabel',
      title: '救助类型',
      width: 160,
    },
    {
      field: 'period',
      slots: { default: 'period' },
      title: '有效期',
      width: 180,
    },
    {
      field: 'agreementNo',
      slots: { default: 'agreement' },
      title: '协议 / 备案号',
      minWidth: 170,
    },
    {
      field: 'expiry',
      slots: { default: 'expiry' },
      title: '到期提醒',
      width: 130,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 190,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusRescueListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadChildren() {
  const res = await getFocusChildListApi(
    { currentPage: 1, pageSize: 300 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  children.value = res.items ?? [];
}

/* ===== 详情 ===== */
const detailOpen = ref(false);
const detail = ref<FocusRescueRecord>();

async function openDetail(row: FocusRescueRecord) {
  detail.value = row;
  detailOpen.value = true;
  try {
    detail.value = (await getFocusRescueDetailApi(row.id)) ?? row;
  } catch {
    message.warning('详情加载失败，已展示列表数据');
  }
}

/* ===== 新增 / 编辑 ===== */
const modalOpen = ref(false);
const modalMode = ref<'add' | 'edit'>('add');
const submitting = ref(false);
const form = reactive<Record<string, any>>({
  id: undefined,
  childId: undefined,
  rescueType: '1',
  disabilityType: '',
  disabilityLevel: '',
  startDate: '',
  endDate: '',
  applyNo: '',
  agreementNo: '',
  agreementStart: '',
  agreementEnd: '',
  filingNo: '',
  remark: '',
});

function resetForm() {
  Object.assign(form, {
    id: undefined,
    childId: undefined,
    rescueType: '1',
    disabilityType: '',
    disabilityLevel: '',
    startDate: '',
    endDate: '',
    applyNo: '',
    agreementNo: '',
    agreementStart: '',
    agreementEnd: '',
    filingNo: '',
    remark: '',
  });
}

function openAdd() {
  modalMode.value = 'add';
  resetForm();
  modalOpen.value = true;
}

function openEdit(row: FocusRescueRecord) {
  modalMode.value = 'edit';
  resetForm();
  Object.assign(form, {
    id: row.id,
    childId: String(row.childId ?? ''),
    rescueType: row.rescueType ?? '1',
    disabilityType: row.disabilityType ?? '',
    disabilityLevel: row.disabilityLevel ?? '',
    startDate: row.startDate ?? '',
    endDate: row.endDate ?? '',
    applyNo: row.applyNo ?? '',
    agreementNo: row.agreementNo ?? '',
    agreementStart: row.agreementStart ?? '',
    agreementEnd: row.agreementEnd ?? '',
    filingNo: row.filingNo ?? '',
    remark: row.remark ?? '',
  });
  modalOpen.value = true;
}

function validateForm() {
  if (!form.childId) {
    return '请选择儿童';
  }
  if (!form.rescueType) {
    return '请选择救助类型';
  }
  if (!form.startDate || !form.endDate) {
    return '请填写救助起止日期';
  }
  if (form.endDate < form.startDate) {
    return '结束日期不能早于开始日期';
  }
  return '';
}

async function submitForm() {
  const err = validateForm();
  if (err) {
    message.warning(err);
    return;
  }
  submitting.value = true;
  try {
    const payload = {
      ...form,
      childId: form.childId ? Number(form.childId) : undefined,
    };
    if (modalMode.value === 'add') {
      await addFocusRescueApi(payload);
      message.success('救助对象已登记，状态为审核中');
    } else {
      await updateFocusRescueApi(payload);
      message.success('救助对象信息已更新');
    }
    modalOpen.value = false;
    reloadTable();
  } finally {
    submitting.value = false;
  }
}

/* ===== 审核 ===== */
const auditOpen = ref(false);
const auditSubmitting = ref(false);
const auditTarget = ref<FocusRescueRecord>();
const auditForm = reactive({
  comment: '',
  filingNo: '',
  pass: '1',
});

function openAudit(row: FocusRescueRecord) {
  auditTarget.value = row;
  auditForm.pass = '1';
  auditForm.comment = '';
  auditForm.filingNo = row.filingNo ?? '';
  auditOpen.value = true;
}

async function submitAudit() {
  if (!auditTarget.value) {
    return;
  }
  if (auditForm.pass !== '1' && !auditForm.comment.trim()) {
    message.warning('退回时必须填写审核意见');
    return;
  }
  auditSubmitting.value = true;
  try {
    await auditFocusRescueApi(auditTarget.value.id, {
      pass: auditForm.pass === '1',
      comment: auditForm.comment.trim() || undefined,
      filingNo: auditForm.filingNo.trim() || undefined,
    });
    message.success(auditForm.pass === '1' ? '审核备案通过' : '已退回至待申请');
    auditOpen.value = false;
    reloadTable();
  } finally {
    auditSubmitting.value = false;
  }
}

onMounted(async () => {
  await loadChildren();
  if (route.query.id) {
    try {
      const res = await getFocusRescueDetailApi(String(route.query.id));
      if (res) {
        openDetail(res);
      }
    } catch {
      // 忽略直达详情失败，不阻塞列表
    }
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
        登记救助对象
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="有效期临近或已过期的已备案/服务记录将进入工作台到期提醒"
        tone="purple"
      />
    </template>
    <template #rescue="{ row }">
      <div>{{ row.rescueNo || '-' }}</div>
      <div v-if="row.applyNo" class="rc-sub">申请号 {{ row.applyNo }}</div>
    </template>
    <template #child="{ row }">
      <div>{{ row.childName || '-' }}</div>
      <div class="rc-sub">{{ row.childNo || '-' }}</div>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || row.status || '-'"
        :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #period="{ row }">
      {{ row.startDate || '-' }} ~ {{ row.endDate || '-' }}
    </template>
    <template #agreement="{ row }">
      <div>协议：{{ row.agreementNo || '-' }}</div>
      <div class="rc-sub">备案：{{ row.filingNo || '-' }}</div>
    </template>
    <template #expiry="{ row }">
      <BaseStatusTag
        v-if="row.expiryState === 'expired' || row.status === '6'"
        text="已到期"
        tone="red"
      />
      <BaseStatusTag
        v-else-if="row.expiring"
        :text="`${row.daysToExpiry ?? 0} 天后到期`"
        tone="orange"
      />
      <span v-else class="rc-sub">—</span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">查看</Button>
      <Button
        v-if="canEdit && EDITABLE.has(row.status ?? '')"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canAudit && ['0', '1'].includes(row.status ?? '')"
        size="small"
        type="link"
        @click="openAudit(row)"
      >
        审核
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    title="救助对象详情"
    wrap-class-name="base-modal-md"
  >
    <Descriptions bordered :column="2" size="small">
      <DescriptionsItem label="救助编号">
        {{ detail?.rescueNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="状态">
        <BaseStatusTag
          :text="detail?.statusLabel || detail?.status || '-'"
          :tone="STATUS_TONES[detail?.status ?? ''] ?? 'blue'"
        />
      </DescriptionsItem>
      <DescriptionsItem label="儿童">
        {{ detail?.childName || '-' }}（{{ detail?.childNo || '-' }}）
      </DescriptionsItem>
      <DescriptionsItem label="救助类型">
        {{ detail?.rescueTypeLabel || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="残疾类别 / 等级">
        {{ detail?.disabilityType || '-' }} /
        {{ detail?.disabilityLevel || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="申请编号">
        {{ detail?.applyNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="有效期">
        {{ detail?.startDate || '-' }} ~ {{ detail?.endDate || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="协议有效期">
        {{ detail?.agreementStart || '-' }} ~ {{ detail?.agreementEnd || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="协议编号">
        {{ detail?.agreementNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="备案编号">
        {{ detail?.filingNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem :span="2" label="备注">
        {{ detail?.remark || '-' }}
      </DescriptionsItem>
      <DescriptionsItem :span="2" label="到期提醒">
        <BaseStatusTag
          v-if="detail?.expiryState === 'expired' || detail?.status === '6'"
          text="已到期"
          tone="red"
        />
        <BaseStatusTag
          v-else-if="detail?.expiring"
          :text="`${detail?.daysToExpiry ?? 0} 天后到期`"
          tone="orange"
        />
        <span v-else>未临近到期</span>
      </DescriptionsItem>
    </Descriptions>
  </Modal>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="submitting"
    :title="modalMode === 'add' ? '登记救助对象' : '编辑救助对象'"
    ok-text="保存"
    wrap-class-name="base-modal-lg"
    @ok="submitForm"
  >
    <Form layout="vertical">
      <div class="rc-grid">
        <FormItem label="儿童" required>
          <Select
            v-model:value="form.childId"
            :disabled="modalMode === 'edit'"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="选择儿童"
            show-search
          />
        </FormItem>
        <FormItem label="救助类型" required>
          <Select v-model:value="form.rescueType" :options="TYPE_OPTIONS" />
        </FormItem>
        <FormItem label="救助开始日期" required>
          <DatePicker
            v-model:value="form.startDate"
            format="YYYY-MM-DD"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem label="救助结束日期" required>
          <DatePicker
            v-model:value="form.endDate"
            format="YYYY-MM-DD"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem label="残疾类别">
          <Input
            v-model:value="form.disabilityType"
            placeholder="如 孤独症谱系障碍"
          />
        </FormItem>
        <FormItem label="残疾等级">
          <Input v-model:value="form.disabilityLevel" placeholder="如 二级" />
        </FormItem>
        <FormItem label="申请编号">
          <Input v-model:value="form.applyNo" placeholder="残联申请编号" />
        </FormItem>
        <FormItem label="协议编号">
          <Input
            v-model:value="form.agreementNo"
            placeholder="定点机构服务协议编号"
          />
        </FormItem>
        <FormItem label="协议开始日期">
          <DatePicker
            v-model:value="form.agreementStart"
            format="YYYY-MM-DD"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem label="协议结束日期">
          <DatePicker
            v-model:value="form.agreementEnd"
            format="YYYY-MM-DD"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem label="备案编号">
          <Input v-model:value="form.filingNo" placeholder="残联备案编号" />
        </FormItem>
        <FormItem label="标准编号">
          <InputNumber
            v-model:value="form.standardId"
            :min="1"
            placeholder="可选"
            style="width: 100%"
          />
        </FormItem>
      </div>
      <FormItem label="备注">
        <Textarea
          v-model:value="form.remark"
          :rows="2"
          placeholder="备注说明"
        />
      </FormItem>
    </Form>
  </Modal>

  <Modal
    v-model:open="auditOpen"
    :confirm-loading="auditSubmitting"
    title="救助对象审核备案"
    ok-text="提交审核"
    @ok="submitAudit"
  >
    <div v-if="auditTarget" class="rc-audit-info">
      {{ auditTarget.childName }} · {{ auditTarget.rescueNo }} · 当前状态：{{
        auditTarget.statusLabel
      }}
    </div>
    <Form layout="vertical">
      <FormItem label="审核结果" required>
        <Select
          v-model:value="auditForm.pass"
          :options="[
            { label: '通过并备案', value: '1' },
            { label: '退回（待申请）', value: '0' },
          ]"
        />
      </FormItem>
      <FormItem v-if="auditForm.pass === '1'" label="备案编号">
        <Input
          v-model:value="auditForm.filingNo"
          placeholder="填写/确认残联备案编号"
        />
      </FormItem>
      <FormItem
        :label="auditForm.pass ? '审核意见' : '退回原因（必填）'"
        :required="!auditForm.pass"
      >
        <Textarea
          v-model:value="auditForm.comment"
          :rows="3"
          placeholder="审核意见"
        />
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.rc-sub {
  font-size: 12px;
  color: #8c8c8c;
}

.rc-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.rc-audit-info {
  padding: 8px 12px;
  margin-bottom: 12px;
  background: #f5f5f5;
  border-radius: 6px;
}
</style>
