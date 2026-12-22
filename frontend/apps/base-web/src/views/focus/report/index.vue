<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type { FocusPlan } from '#/api/focus/plan';
import type {
  FocusReport,
  FocusReportTrend,
  FocusReportTrendPoint,
} from '#/api/focus/report';
import type { FocusStageReview } from '#/api/focus/stageReview';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  message,
  Modal,
  Select,
  Table,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import { getFocusPlanListApi } from '#/api/focus/plan';
import {
  generateFocusReportApi,
  getFocusReportListApi,
  getFocusReportTrendApi,
  invalidateFocusReportApi,
  signFocusReportApi,
  submitFocusReportApi,
  updateFocusReportDraftApi,
} from '#/api/focus/report';
import { getFocusStageReviewListApi } from '#/api/focus/stageReview';

import ReportTrendChart from './components/ReportTrendChart.vue';

defineOptions({ name: 'FocusReportList' });

const REPORT_TYPE_OPTIONS = [
  { label: '阶段报告', value: '1' },
  { label: '结案报告', value: '2' },
  { label: '评估报告', value: '3' },
  { label: '家长版', value: '4' },
];
const REPORT_TYPE_LABELS: Record<string, string> = {
  '1': '阶段报告',
  '2': '结案报告',
  '3': '评估报告',
  '4': '家长版',
};
const REPORT_STATUS_OPTIONS = [
  { label: '草稿', value: '0' },
  { label: '待审核', value: '1' },
  { label: '已签发', value: '2' },
  { label: '已作废', value: '3' },
];
const REPORT_STATUS_LABELS: Record<string, string> = {
  '0': '草稿',
  '1': '待审核',
  '2': '已签发',
  '3': '已作废',
};
const REPORT_STATUS_TONES: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'amber',
  '2': 'green',
  '3': 'red',
};
const TREND_TONES: Record<string, BaseTone> = {
  下降: 'red',
  提高: 'green',
  持平: 'blue',
};

const accessStore = useAccessStore();
const router = useRouter();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canGenerate = computed(() => hasPerm('focus:report:generate'));
const canEdit = computed(() => hasPerm('focus:report:edit'));
const canSubmit = computed(() => hasPerm('focus:report:submit'));
const canSign = computed(() => hasPerm('focus:report:sign'));
const canInvalidate = computed(() => hasPerm('focus:report:invalidate'));
const canList = computed(() => hasPerm('focus:report:list'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const children = ref<FocusChild[]>([]);
const childOptions = computed(() =>
  children.value.map((child) => ({
    label: `${child.name ?? '未命名'}${child.childNo ? ` · ${child.childNo}` : ''}`,
    value: String(child.id),
  })),
);

function reloadTable() {
  const gridApi = (tablePageRef.value as any)?.gridApi;
  gridApi?.query?.();
}

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-';
}
function fmtDate(value?: string) {
  return value ? String(value).slice(0, 10) : '-';
}
function fmtPercent(value?: number | string) {
  if (value === undefined || value === null || value === '') return '-';
  const num = Number(value);
  if (Number.isNaN(num)) return '-';
  const percent = num <= 1 ? num * 100 : num;
  return `${percent.toFixed(1)}%`;
}
function fmtNumber(value?: number | string, digits = 1) {
  if (value === undefined || value === null || value === '') return '-';
  const num = Number(value);
  return Number.isNaN(num) ? '-' : num.toFixed(digits);
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '报告编号 / 儿童姓名' },
      fieldName: 'keyword',
      label: '关键字',
    },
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
        options: REPORT_STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: REPORT_TYPE_OPTIONS,
        placeholder: '全部类型',
      },
      fieldName: 'reportType',
      label: '类型',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'reportNo',
      slots: { default: 'report' },
      title: '报告编号',
      width: 190,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童',
      width: 160,
    },
    {
      field: 'reportType',
      slots: { default: 'reportType' },
      title: '类型',
      width: 100,
    },
    {
      field: 'periodStart',
      slots: { default: 'period' },
      title: '报告周期',
      width: 190,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 100,
    },
    {
      field: 'trend',
      slots: { default: 'trend' },
      title: '趋势 / 平均表现',
      width: 170,
    },
    {
      field: 'signedByName',
      slots: { default: 'signed' },
      title: '签发',
      width: 160,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 280,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusReportListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadChildren() {
  const res = await getFocusChildListApi(
    { currentPage: 1, pageSize: 200 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  children.value = res.items ?? [];
}

/* ===== 生成 / 更正报告 ===== */
const genOpen = ref(false);
const genSubmitting = ref(false);
const genMode = ref<'correct' | 'new'>('new');
const genChildOptions = computed(() => childOptions.value);
const planOptions = ref<{ label: string; value: string }[]>([]);
const reviewOptions = ref<{ label: string; value: string }[]>([]);
const planLoading = ref(false);
const reviewLoading = ref(false);
const genForm = reactive<{
  childId?: string;
  originReportId?: string;
  periodEnd: string;
  periodStart: string;
  planId?: string;
  reportType: string;
  reviewId?: string;
}>({
  childId: undefined,
  originReportId: undefined,
  periodEnd: '',
  periodStart: '',
  planId: undefined,
  reportType: '1',
  reviewId: undefined,
});

function todayStr() {
  const d = new Date();
  const p = (n: number) => `${n}`.padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}
function monthStartStr() {
  const d = new Date();
  const p = (n: number) => `${n}`.padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-01`;
}

async function loadPlanOptions(childId?: string, selectedPlanId?: string) {
  planOptions.value = [];
  if (!childId) return;
  planLoading.value = true;
  try {
    const res = await getFocusPlanListApi(
      { currentPage: 1, pageSize: 100 },
      { childId },
    );
    const list: FocusPlan[] = res.items ?? [];
    planOptions.value = list.map((plan) => ({
      label: `${plan.planNo || '计划'} · V${plan.versionNo ?? '-'} · ${
        plan.cycleStart || '?'
      } ~ ${plan.cycleEnd || '?'}`,
      value: String(plan.id),
    }));
    if (
      selectedPlanId &&
      !planOptions.value.some((o) => o.value === selectedPlanId)
    ) {
      planOptions.value.unshift({
        label: selectedPlanId,
        value: selectedPlanId,
      });
    }
  } finally {
    planLoading.value = false;
  }
}

async function loadReviewOptions(
  childId?: string,
  planId?: string,
  selectedReviewId?: string,
) {
  reviewOptions.value = [];
  if (!childId || !planId) return;
  reviewLoading.value = true;
  try {
    const res = await getFocusStageReviewListApi(
      { currentPage: 1, pageSize: 100 },
      { childId, planId, status: '2' },
    );
    const list: FocusStageReview[] = res.items ?? [];
    reviewOptions.value = list.map((review) => ({
      label: `${review.reviewNo || '阶段评量'} · ${fmtDate(review.reviewDate)} · 达成率 ${fmtPercent(review.overallRate)}`,
      value: String(review.id),
    }));
    if (
      selectedReviewId &&
      !reviewOptions.value.some((o) => o.value === selectedReviewId)
    ) {
      reviewOptions.value.unshift({
        label: selectedReviewId,
        value: selectedReviewId,
      });
    }
  } finally {
    reviewLoading.value = false;
  }
}

function resetGenForm() {
  genForm.childId = undefined;
  genForm.planId = undefined;
  genForm.reviewId = undefined;
  genForm.originReportId = undefined;
  genForm.reportType = '1';
  genForm.periodStart = monthStartStr();
  genForm.periodEnd = todayStr();
  planOptions.value = [];
  reviewOptions.value = [];
}

function openGenerate() {
  if (!canGenerate.value) return;
  genMode.value = 'new';
  resetGenForm();
  genOpen.value = true;
}

async function openCorrect(row: FocusReport) {
  if (!canGenerate.value) return;
  genMode.value = 'correct';
  genForm.childId = row.childId ? String(row.childId) : undefined;
  genForm.planId = row.planId ? String(row.planId) : undefined;
  genForm.reviewId = row.reviewId ? String(row.reviewId) : undefined;
  genForm.originReportId = String(row.id);
  genForm.reportType = row.reportType || '1';
  genForm.periodStart = fmtDate(row.periodStart);
  genForm.periodEnd = fmtDate(row.periodEnd);
  planOptions.value = [];
  reviewOptions.value = [];
  genOpen.value = true;
  if (genForm.childId) {
    await loadPlanOptions(genForm.childId, genForm.planId);
    await loadReviewOptions(genForm.childId, genForm.planId, genForm.reviewId);
  }
}

async function onGenChildChange() {
  if (genMode.value === 'correct') return;
  genForm.planId = undefined;
  genForm.reviewId = undefined;
  reviewOptions.value = [];
  await loadPlanOptions(genForm.childId);
}

async function onGenPlanChange() {
  if (genMode.value === 'correct') return;
  genForm.reviewId = undefined;
  await loadReviewOptions(genForm.childId, genForm.planId);
}

async function submitGenerate() {
  if (!genForm.childId) {
    message.warning('请选择儿童');
    return;
  }
  if (!genForm.planId) {
    message.warning('请选择个别化计划');
    return;
  }
  if (!genForm.reviewId) {
    message.warning('请选择已确认的阶段评量');
    return;
  }
  if (!genForm.periodStart || !genForm.periodEnd) {
    message.warning('请选择报告周期');
    return;
  }
  if (genForm.periodStart > genForm.periodEnd) {
    message.warning('报告周期开始日期不能晚于结束日期');
    return;
  }
  genSubmitting.value = true;
  try {
    await generateFocusReportApi({
      childId: genForm.childId,
      planId: genForm.planId,
      reviewId: genForm.reviewId,
      periodStart: genForm.periodStart,
      periodEnd: genForm.periodEnd,
      reportType: genForm.reportType || '1',
      originReportId: genForm.originReportId || undefined,
    });
    message.success(
      genMode.value === 'correct' ? '更正版报告已生成' : '报告草稿已生成',
    );
    genOpen.value = false;
    reloadTable();
  } finally {
    genSubmitting.value = false;
  }
}

/* ===== 编辑建议（仅草稿） ===== */
const editOpen = ref(false);
const editSubmitting = ref(false);
const editForm = reactive<{
  id?: number | string;
  remark: string;
  suggestions: string;
}>({ id: undefined, remark: '', suggestions: '' });

function openEdit(row: FocusReport) {
  if (!canEdit.value || row.status !== '0') return;
  editForm.id = row.id;
  editForm.suggestions = row.suggestions ?? '';
  editForm.remark = row.remark ?? '';
  editOpen.value = true;
}

async function submitEdit() {
  if (!editForm.id) return;
  if (editForm.suggestions.trim().length > 2000) {
    message.warning('建议内容不超过 2000 字');
    return;
  }
  if (editForm.remark.trim().length > 500) {
    message.warning('备注不超过 500 字');
    return;
  }
  editSubmitting.value = true;
  try {
    await updateFocusReportDraftApi({
      id: editForm.id,
      suggestions: editForm.suggestions.trim(),
      remark: editForm.remark.trim() || undefined,
    });
    message.success('报告建议已保存（草稿）');
    editOpen.value = false;
    reloadTable();
  } finally {
    editSubmitting.value = false;
  }
}

/* ===== 提交审核 / 签发 ===== */
function openSubmit(row: FocusReport) {
  if (!canSubmit.value || row.status !== '0') return;
  Modal.confirm({
    title: '提交审核',
    content: `确认将报告 ${row.reportNo} 提交审核？提交后将不能修改建议。`,
    okText: '确认提交',
    cancelText: '取消',
    async onOk() {
      await submitFocusReportApi(row.id);
      message.success('报告已提交审核');
      reloadTable();
    },
  });
}

function openSign(row: FocusReport) {
  if (!canSign.value || row.status !== '1') return;
  Modal.confirm({
    title: '签发报告',
    content: `确认签发报告 ${row.reportNo}？签发后将写入电子签名与时间戳并封存快照，后续修改不影响已签发版本。`,
    okText: '确认签发',
    cancelText: '取消',
    async onOk() {
      await signFocusReportApi(row.id);
      message.success('报告已签发并封存快照');
      reloadTable();
    },
  });
}

/* ===== 作废 ===== */
const invalidOpen = ref(false);
const invalidSubmitting = ref(false);
const invalidTarget = ref<FocusReport | undefined>(undefined);
const invalidReason = ref('');

function openInvalid(row: FocusReport) {
  if (!canInvalidate.value || row.status !== '2') return;
  invalidTarget.value = row;
  invalidReason.value = '';
  invalidOpen.value = true;
}

async function submitInvalid() {
  if (!invalidTarget.value) return;
  const reason = invalidReason.value.trim();
  if (!reason) {
    message.warning('请填写作废原因');
    return;
  }
  if (reason.length > 500) {
    message.warning('作废原因不超过 500 字');
    return;
  }
  invalidSubmitting.value = true;
  try {
    await invalidateFocusReportApi(invalidTarget.value.id, reason);
    message.success('报告已作废，原快照保持留痕');
    invalidOpen.value = false;
    reloadTable();
  } finally {
    invalidSubmitting.value = false;
  }
}

/* ===== 历史报告趋势（T22） ===== */
const trendOpen = ref(false);
const trendLoading = ref(false);
const trendChildId = ref<string | undefined>(undefined);
const trendData = ref<FocusReportTrend | undefined>(undefined);
const trendChildSuffix = computed(() =>
  trendData.value?.childNo ? `（${trendData.value.childNo}）` : '',
);
const latestTrendPoint = computed(() => {
  const pts = trendData.value?.points ?? [];
  return pts.length > 0 ? pts[pts.length - 1] : undefined;
});
const hasTrendContent = computed(
  () =>
    (trendData.value?.points?.length ?? 0) > 0 ||
    (trendData.value?.missingReports?.length ?? 0) > 0,
);
const trendColumns = [
  { dataIndex: 'period', key: 'period', title: '报告周期', width: 190 },
  { dataIndex: 'reportNo', key: 'reportNo', title: '报告编号', width: 180 },
  { dataIndex: 'trend', key: 'trend', title: '趋势', width: 110 },
  { dataIndex: 'avg', key: 'avg', title: '平均表现（基线→当前）', width: 190 },
  { dataIndex: 'delta', key: 'delta', title: '变化', width: 100 },
  { dataIndex: 'signed', key: 'signed', title: '签发', width: 170 },
  { fixed: 'right' as const, key: 'action', title: '操作', width: 100 },
];

function openTrend() {
  trendChildId.value = undefined;
  trendData.value = undefined;
  trendOpen.value = true;
}

async function onTrendChildChange() {
  trendData.value = undefined;
  if (!trendChildId.value) return;
  trendLoading.value = true;
  try {
    trendData.value = await getFocusReportTrendApi(trendChildId.value);
  } catch (error: any) {
    message.error(error?.message || '历史趋势加载失败');
  } finally {
    trendLoading.value = false;
  }
}

function openTrendPoint(point: FocusReportTrendPoint) {
  if (!point?.reportId) return;
  trendOpen.value = false;
  router.push({
    path: '/focus/report/detail',
    query: { id: String(point.reportId) },
  });
}

function openDetail(row: FocusReport) {
  router.push({ path: '/focus/report/detail', query: { id: String(row.id) } });
}

onMounted(async () => {
  await loadChildren();
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button
        v-if="canList"
        class="rp-trend-btn"
        data-testid="report-trend-open"
        @click="openTrend"
      >
        历史趋势
      </Button>
      <Button v-if="canGenerate" type="primary" @click="openGenerate">
        生成报告
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="草稿 → 待审核 → 已签发；签发后快照锁定，更正需作废后重新生成"
        tone="purple"
      />
    </template>

    <template #report="{ row }">
      <Button class="rp-link" size="small" type="link" @click="openDetail(row)">
        {{ row.reportNo || '-' }}
      </Button>
      <div v-if="row.originReportNo" class="rp-sub">
        更正自 {{ row.originReportNo }}
      </div>
    </template>
    <template #child="{ row }">
      <div class="rp-cell">
        <span>{{ row.childName || '-' }}</span>
        <span v-if="row.childNo" class="rp-sub">{{ row.childNo }}</span>
      </div>
    </template>
    <template #reportType="{ row }">
      {{ REPORT_TYPE_LABELS[row.reportType ?? ''] || row.reportType || '-' }}
    </template>
    <template #period="{ row }">
      <span class="rp-period">
        {{ fmtDate(row.periodStart) }} ~ {{ fmtDate(row.periodEnd) }}
      </span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="REPORT_STATUS_LABELS[row.status ?? ''] || row.status || '-'"
        :tone="REPORT_STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #trend="{ row }">
      <div class="rp-cell">
        <BaseStatusTag
          v-if="row.trend"
          :text="row.trend"
          :tone="TREND_TONES[row.trend] ?? 'blue'"
        />
        <span v-else class="rp-sub">-</span>
        <span v-if="row.baseAvgRatio !== undefined" class="rp-sub">
          {{ Number(row.baseAvgRatio).toFixed(1) }}% →
          {{ Number(row.currentAvgRatio ?? 0).toFixed(1) }}%
        </span>
      </div>
    </template>
    <template #signed="{ row }">
      <div v-if="row.signedAt" class="rp-cell">
        <span>{{ row.signedByName || '-' }}</span>
        <span class="rp-sub">{{ fmtTime(row.signedAt) }}</span>
      </div>
      <span v-else class="rp-sub">未签发</span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">查看</Button>
      <Button
        v-if="canEdit && row.status === '0'"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canSubmit && row.status === '0'"
        size="small"
        type="link"
        @click="openSubmit(row)"
      >
        提交审核
      </Button>
      <Button
        v-if="canSign && row.status === '1'"
        size="small"
        type="link"
        @click="openSign(row)"
      >
        签发
      </Button>
      <Button
        v-if="canInvalidate && row.status === '2'"
        danger
        size="small"
        type="link"
        @click="openInvalid(row)"
      >
        作废
      </Button>
      <Button
        v-if="canGenerate && row.status === '3'"
        size="small"
        type="link"
        @click="openCorrect(row)"
      >
        更正
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 生成 / 更正报告 -->
  <Modal
    v-model:open="genOpen"
    :confirm-loading="genSubmitting"
    :title="genMode === 'correct' ? '生成更正版报告' : '生成阶段报告'"
    ok-text="生成草稿"
    wrap-class-name="base-modal-md"
    @ok="submitGenerate"
  >
    <div v-if="genMode === 'correct'" class="rp-notice">
      将基于原报告周期、计划与阶段评量重新汇总快照，生成更正版报告（编号追加 -C1
      / -C2 …），原报告保持留痕。
    </div>
    <Form layout="vertical">
      <FormItem label="儿童" required>
        <Select
          v-model:value="genForm.childId"
          :disabled="genMode === 'correct'"
          :loading="planLoading"
          :options="genChildOptions"
          option-filter-prop="label"
          placeholder="请选择儿童"
          show-search
          @change="onGenChildChange"
        />
      </FormItem>
      <FormItem label="个别化计划" required>
        <Select
          v-model:value="genForm.planId"
          :disabled="genMode === 'correct'"
          :loading="planLoading"
          :options="planOptions"
          option-filter-prop="label"
          placeholder="请选择计划"
          show-search
          @change="onGenPlanChange"
        />
      </FormItem>
      <FormItem label="已确认阶段评量" required>
        <Select
          v-model:value="genForm.reviewId"
          :disabled="genMode === 'correct'"
          :loading="reviewLoading"
          :options="reviewOptions"
          option-filter-prop="label"
          placeholder="请选择已确认的阶段评量"
          show-search
        />
      </FormItem>
      <div class="rp-date-row">
        <FormItem label="周期开始" required>
          <input
            v-model="genForm.periodStart"
            :disabled="genMode === 'correct'"
            class="rp-date-input"
            type="date"
          />
        </FormItem>
        <FormItem label="周期结束" required>
          <input
            v-model="genForm.periodEnd"
            :disabled="genMode === 'correct'"
            class="rp-date-input"
            type="date"
          />
        </FormItem>
      </div>
      <div class="rp-sub">
        报告生成需要：基线已完成评估、已确认阶段评量、周期内至少一场已完成训练。
      </div>
    </Form>
  </Modal>

  <!-- 历史报告趋势 -->
  <Modal
    v-model:open="trendOpen"
    :footer="null"
    title="历史报告趋势"
    width="940px"
    wrap-class-name="base-modal-md"
  >
    <div class="rp-trend-modal">
      <div class="rp-trend-filter">
        <span class="rp-trend-filter__label">选择儿童：</span>
        <Select
          v-model:value="trendChildId"
          class="rp-trend-select"
          :options="childOptions"
          option-filter-prop="label"
          placeholder="请选择儿童查看趋势"
          show-search
          style="width: 340px"
          @change="onTrendChildChange"
        />
      </div>
      <div v-if="!trendChildId" class="rp-trend-empty">
        请选择儿童，查看历次已签发报告的趋势变化（草稿、待审核、已作废报告不计入）。
      </div>
      <div v-else-if="trendLoading" class="rp-trend-empty">
        正在加载历史趋势…
      </div>
      <template v-else-if="trendData">
        <div v-if="!hasTrendContent" class="rp-trend-empty">
          该儿童暂无已签发报告，签发报告后可在此查看趋势。
        </div>
        <template v-else>
          <div class="rp-trend-summary">
            <div class="rp-trend-stat">
              <span>儿童</span>
              <strong>
                {{ trendData.childName || '-' }}
                <small v-if="trendData.childNo">{{ trendChildSuffix }}</small>
              </strong>
            </div>
            <div class="rp-trend-stat">
              <span>已签发报告</span>
              <strong>{{ trendData.reportCount ?? 0 }} 份</strong>
            </div>
            <div class="rp-trend-stat">
              <span>最新平均表现</span>
              <strong>
                {{ fmtNumber(latestTrendPoint?.currentAvgRatio, 1) }}%
                <BaseStatusTag
                  v-if="latestTrendPoint?.trend"
                  :text="latestTrendPoint.trend"
                  :tone="TREND_TONES[latestTrendPoint.trend] ?? 'blue'"
                />
              </strong>
            </div>
            <div class="rp-trend-stat">
              <span>能力维度</span>
              <strong>{{ trendData.dimensionCodes?.length ?? 0 }} 个</strong>
            </div>
          </div>
          <ReportTrendChart
            v-if="(trendData.points?.length ?? 0) > 0"
            :dimension-codes="trendData.dimensionCodes"
            :dimension-names="trendData.dimensionNames"
            :points="trendData.points ?? []"
          />
          <div
            v-if="(trendData.missingReports?.length ?? 0) > 0"
            class="rp-missing"
            data-testid="report-trend-missing"
          >
            <div class="rp-missing__title">
              未生成（已确认阶段评量
              {{ trendData.missingReports?.length }} 项尚未签发报告）
            </div>
            <div
              v-for="m in trendData.missingReports"
              :key="m.reviewId"
              class="rp-missing__item"
            >
              <BaseStatusTag text="未生成" tone="orange" />
              <span class="rp-missing__main">
                阶段评量 {{ m.reviewNo || '-' }}（{{ fmtDate(m.reviewDate) }}）
              </span>
              <span class="rp-sub">
                {{ m.planNo || ''
                }}{{ m.planVersion ? ` V${m.planVersion}` : '' }} ·
                {{ m.hint || '尚未生成已签发报告' }}
              </span>
            </div>
          </div>
          <div
            v-if="(trendData.points?.length ?? 0) > 0"
            class="rp-trend-table"
          >
            <Table
              :columns="trendColumns"
              :data-source="trendData.points ?? []"
              :pagination="false"
              :scroll="{ x: 900 }"
              bordered
              row-key="reportId"
              size="small"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'period'">
                  {{ fmtDate(record.periodStart) }} ~
                  {{ fmtDate(record.periodEnd) }}
                </template>
                <template v-else-if="column.key === 'reportNo'">
                  <Button
                    class="rp-link rp-trend-link"
                    size="small"
                    type="link"
                    @click="openTrendPoint(record)"
                  >
                    {{ record.reportNo || '-' }}
                  </Button>
                </template>
                <template v-else-if="column.key === 'trend'">
                  <BaseStatusTag
                    v-if="record.trend"
                    :text="record.trend"
                    :tone="TREND_TONES[record.trend] ?? 'blue'"
                  />
                  <span v-else>-</span>
                </template>
                <template v-else-if="column.key === 'avg'">
                  {{ fmtNumber(record.baseAvgRatio, 1) }}% →
                  {{ fmtNumber(record.currentAvgRatio, 1) }}%
                </template>
                <template v-else-if="column.key === 'delta'">
                  <span
                    :class="
                      Number(record.delta) > 0
                        ? 'rp-up'
                        : Number(record.delta) < 0
                          ? 'rp-down'
                          : ''
                    "
                  >
                    {{ Number(record.delta) > 0 ? '+' : ''
                    }}{{ fmtNumber(record.delta, 1) }}
                  </span>
                </template>
                <template v-else-if="column.key === 'signed'">
                  <div>{{ record.signedByName || '-' }}</div>
                  <div class="rp-sub">{{ fmtTime(record.signedAt) }}</div>
                </template>
                <template v-else-if="column.key === 'action'">
                  <Button
                    size="small"
                    type="link"
                    @click="openTrendPoint(record)"
                  >
                    查看报告
                  </Button>
                </template>
              </template>
            </Table>
          </div>
          <div class="rp-sub">
            趋势口径：仅展示已签发报告，按报告周期升序；作废与原快照保留留痕但不计入趋势。
          </div>
        </template>
      </template>
    </div>
  </Modal>

  <!-- 编辑建议 -->
  <Modal
    v-model:open="editOpen"
    :confirm-loading="editSubmitting"
    ok-text="保存草稿"
    title="编辑报告建议（草稿）"
    wrap-class-name="base-modal-md"
    @ok="submitEdit"
  >
    <Form layout="vertical">
      <FormItem label="建议内容（模板可编辑）" required>
        <Textarea
          v-model:value="editForm.suggestions"
          :maxlength="2000"
          :rows="8"
          placeholder="请填写报告建议"
          show-count
        />
      </FormItem>
      <FormItem label="备注">
        <Textarea
          v-model:value="editForm.remark"
          :maxlength="500"
          :rows="2"
          placeholder="可选"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 作废报告 -->
  <Modal
    v-model:open="invalidOpen"
    :confirm-loading="invalidSubmitting"
    ok-text="确认作废"
    title="作废报告"
    wrap-class-name="base-modal-md"
    @ok="submitInvalid"
  >
    <div class="rp-notice">
      确认作废报告
      {{
        invalidTarget?.reportNo
      }}？作废后快照保持原样留痕，需更正时可基于作废报告生成更正版。
    </div>
    <Form layout="vertical">
      <FormItem label="作废原因" required>
        <Textarea
          v-model:value="invalidReason"
          :maxlength="500"
          :rows="3"
          placeholder="请填写作废原因（必填）"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.rp-link {
  padding-left: 0;
  font-weight: 600;
}

.rp-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: flex-start;
}

.rp-sub {
  font-size: 12px;
  color: #64748b;
}

.rp-period {
  font-variant-numeric: tabular-nums;
}

.rp-notice {
  padding: 8px 12px;
  margin-bottom: 12px;
  font-size: 13px;
  line-height: 1.6;
  color: #7c2d12;
  background: #fff7ed;
  border-radius: 8px;
}

.rp-date-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.rp-date-input {
  width: 100%;
  height: 32px;
  padding: 0 10px;
  outline: none;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
}

.rp-date-input:focus {
  border-color: #1677ff;
}

.rp-trend-modal {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rp-trend-filter {
  display: flex;
  gap: 8px;
  align-items: center;
}

.rp-trend-filter__label {
  font-size: 13px;
  color: #334155;
}

.rp-trend-empty {
  padding: 32px 16px;
  font-size: 13px;
  color: #64748b;
  text-align: center;
  background: #f8fafc;
  border-radius: 10px;
}

.rp-trend-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.rp-trend-stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.rp-trend-stat span {
  font-size: 12px;
  color: #64748b;
}

.rp-trend-stat strong {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  font-size: 15px;
  color: #0f172a;
}

.rp-trend-stat small {
  font-size: 12px;
  font-weight: 400;
  color: #64748b;
}

.rp-trend-table {
  max-height: 260px;
  overflow: auto;
}

.rp-up {
  font-weight: 600;
  color: #059669;
}

.rp-down {
  font-weight: 600;
  color: #dc2626;
}

@media (width <= 900px) {
  .rp-trend-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.rp-missing {
  padding: 12px 14px;
  margin-bottom: 10px;
  background: #fffbe6;
  border: 1px solid #ffe58f;
  border-radius: 8px;
}

.rp-missing__title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #ad6800;
}

.rp-missing__item {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  padding: 4px 0;
  font-size: 13px;
}

.rp-missing__main {
  font-weight: 500;
}
</style>
