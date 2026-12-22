<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusAssessmentDetail,
  FocusAssessmentDimension,
  FocusAssessmentExport,
  FocusAssessmentItem,
  FocusAssessmentItemForm,
  FocusAssessmentReport,
  FocusAssessmentReportDimension,
} from '#/api/focus/assessment';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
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
  deleteFocusAssessmentItemApi,
  exportFocusAssessmentReportApi,
  getFocusAssessmentDetailApi,
  getFocusAssessmentReportApi,
  invalidateFocusAssessmentApi,
  reviewFocusAssessmentApi,
  saveFocusAssessmentItemApi,
  submitFocusAssessmentApi,
} from '#/api/focus/assessment';

import AssessmentRadarChart from './components/AssessmentRadarChart.vue';

defineOptions({ name: 'FocusAssessmentDetail' });

const ASSESS_TYPE_LABELS: Record<string, string> = {
  '1': '基线评估',
  '2': '阶段评估',
  '3': '复评',
};
const ASSESS_STATUS_LABELS: Record<string, string> = {
  '0': '待开始',
  '1': '进行中',
  '2': '待复核',
  '3': '已完成',
  '4': '已作废',
};
const ASSESS_STATUS_TONE: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'orange',
  '3': 'green',
  '4': 'red',
};
const RESULT_LEVEL_LABELS: Record<string, string> = {
  '1': '独立完成',
  '2': '提示下完成',
  '3': '未能完成',
  '4': '未评估',
};
const RESULT_LEVEL_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'blue',
  '3': 'red',
  '4': 'amber',
};
const RESULT_LEVEL_OPTIONS = [
  { label: '1 独立完成', value: '1' },
  { label: '2 提示下完成', value: '2' },
  { label: '3 未能完成', value: '3' },
  { label: '4 未评估（不参与计分）', value: '4' },
];
const PROMPT_LEVEL_LABELS: Record<string, string> = {
  '0': '无提示',
  '1': '语言提示',
  '2': '手势提示',
  '3': '肢体辅助',
};
const PROMPT_LEVEL_OPTIONS = [
  { label: '0 无提示', value: '0' },
  { label: '1 语言提示', value: '1' },
  { label: '2 手势提示', value: '2' },
  { label: '3 肢体辅助', value: '3' },
];
const DATA_SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '专业观察',
  '3': '模拟数据',
};
const DATA_SOURCE_OPTIONS = [
  { label: '设备采集', value: '1' },
  { label: '专业观察', value: '2' },
  { label: '模拟数据', value: '3' },
];
const ITEM_EMPTY_TEXT =
  '尚未录入表现项，每个维度至少录入 1 条有效结果（等级 1 / 2 / 3；未能完成选 3）方可提交复核';

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();

function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canEdit = computed(() => hasPerm('focus:assessment:edit'));
const canSubmit = computed(() => hasPerm('focus:assessment:submit'));
const canReview = computed(() => hasPerm('focus:assessment:review'));
const canInvalidate = computed(() => hasPerm('focus:assessment:invalidate'));
const canCompare = computed(() => hasPerm('focus:assessment:compare'));
const canExport = computed(() => hasPerm('focus:assessment:export'));

const assessmentId = computed(() => String(route.query.id ?? ''));
const loading = ref(false);
const detail = ref<FocusAssessmentDetail>();
const report = ref<FocusAssessmentReport>();
const reportLoading = ref(false);

const dimensions = computed<FocusAssessmentDimension[]>(
  () => detail.value?.dimensions ?? [],
);
const isInProgress = computed(() => detail.value?.status === '1');
const isPendingReview = computed(() => detail.value?.status === '2');
const isDone = computed(() => detail.value?.status === '3');
const isVoid = computed(() => detail.value?.status === '4');
const isCalibrated = computed(() => detail.value?.thresholdCalibrated === '1');
const canOperateItems = computed(() => canEdit.value && isInProgress.value);

const coveredDimensionCount = computed(
  () => dimensions.value.filter((dim) => isDimensionCovered(dim)).length,
);
const missingDimensions = computed(() =>
  dimensions.value.filter((dim) => !isDimensionCovered(dim)),
);

function isDimensionCovered(dim: FocusAssessmentDimension) {
  return (dim.items ?? []).some((item) =>
    ['1', '2', '3'].includes(item.resultLevel ?? ''),
  );
}

function typeText(value?: string) {
  return ASSESS_TYPE_LABELS[value ?? ''] ?? value ?? '-';
}
function statusText(value?: string) {
  return ASSESS_STATUS_LABELS[value ?? ''] ?? value ?? '-';
}
function resultText(value?: string) {
  return RESULT_LEVEL_LABELS[value ?? ''] ?? value ?? '-';
}
function resultTone(value?: string): BaseTone {
  return RESULT_LEVEL_TONE[value ?? ''] ?? 'blue';
}
function promptText(value?: string) {
  if (value === undefined || value === null || value === '') return '-';
  return PROMPT_LEVEL_LABELS[value] ?? value;
}
function dataSourceText(value?: string) {
  return DATA_SOURCE_LABELS[value ?? ''] ?? value ?? '-';
}
function reactionText(item: FocusAssessmentItem) {
  if (item.reactionMs === undefined || item.reactionMs === null) return '-';
  return `${item.reactionMs} ms`;
}
function roundsText(item: FocusAssessmentItem) {
  if (item.rounds === undefined || item.rounds === null) return '-';
  return `${item.rounds} 轮`;
}
function displayValue(value?: null | number | string) {
  if (value === undefined || value === null || value === '') return '-';
  return String(value);
}
function weightText(value?: null | number | string) {
  return `权重 ${displayValue(value)}`;
}

async function loadReport() {
  if (!assessmentId.value) return;
  reportLoading.value = true;
  try {
    report.value = await getFocusAssessmentReportApi(assessmentId.value);
  } catch {
    report.value = undefined;
  } finally {
    reportLoading.value = false;
  }
}

async function loadDetail() {
  if (!assessmentId.value) {
    message.warning('缺少评估 ID');
    return;
  }
  loading.value = true;
  try {
    detail.value = await getFocusAssessmentDetailApi(assessmentId.value);
    if (detail.value?.status === '3') {
      await loadReport();
    } else {
      report.value = undefined;
    }
  } catch {
    detail.value = undefined;
    report.value = undefined;
  } finally {
    loading.value = false;
  }
}

/* ===== 评估报告 / 导出 / 复评对比 ===== */
const reportRadarLabels = computed(
  () => report.value?.dimensions.map((dim) => dim.dimensionName) ?? [],
);
const reportRadarRawTexts = computed(() => [
  (report.value?.dimensions ?? []).map((dim) =>
    dim.evaluated === true
      ? `${displayValue(dim.score)} / ${displayValue(dim.maxScore)}`
      : '未评估',
  ),
]);
const reportRadarSeries = computed(() => {
  const values = (report.value?.dimensions ?? []).map((dim) => {
    if (dim.evaluated !== true) return null;
    const score = Number(dim.score);
    const max = Number(dim.maxScore);
    if (Number.isNaN(score) || Number.isNaN(max) || max <= 0) return null;
    return (score / max) * 100;
  });
  return [{ color: '#2563eb', name: '维度得分率', values }];
});

function dimensionScoreText(dim: FocusAssessmentReportDimension) {
  if (dim.evaluated !== true) return '未评估';
  return `${displayValue(dim.score)} / ${displayValue(dim.maxScore)}`;
}
function dimensionRatioText(dim: FocusAssessmentReportDimension) {
  if (dim.evaluated !== true || dim.ratio === null || dim.ratio === undefined) {
    return '未评估';
  }
  const ratio = Number(dim.ratio);
  if (Number.isNaN(ratio)) return '-';
  return `${ratio.toFixed(1)}%`;
}

const exportOpen = ref(false);
const exporting = ref(false);
const exportResult = ref<FocusAssessmentExport>();

async function doExportReport() {
  exporting.value = true;
  try {
    exportResult.value = await exportFocusAssessmentReportApi(
      assessmentId.value,
    );
    exportOpen.value = true;
  } finally {
    exporting.value = false;
  }
}

function goCompare() {
  if (!detail.value?.childId) {
    message.warning('缺少儿童信息，无法进入复评对比');
    return;
  }
  router.push({
    path: '/focus/assessment/compare',
    query: {
      baseId: String(assessmentId.value),
      childId: String(detail.value.childId),
    },
  });
}

/* ===== 表现项表格 ===== */
const itemColumns = computed(() => {
  const columns: {
    dataIndex?: string;
    fixed?: 'left' | 'right';
    key?: string;
    title: string;
    width?: number;
  }[] = [
    { dataIndex: 'itemName', title: '表现项名称', width: 150 },
    { dataIndex: 'itemKey', title: '项标识 itemKey', width: 140 },
    { dataIndex: 'resultLevel', title: '结果等级', width: 100 },
    { dataIndex: 'promptLevel', title: '提示等级', width: 100 },
    { dataIndex: 'reactionMs', title: '反应时', width: 90 },
    { dataIndex: 'rounds', title: '轮次', width: 80 },
    { dataIndex: 'score', title: '参考分值', width: 90 },
    { dataIndex: 'recorderName', title: '记录人', width: 100 },
  ];
  if (canOperateItems.value) {
    columns.push({ key: 'action', title: '操作', width: 120 });
  }
  return columns;
});

/* ===== 添加 / 编辑表现项 ===== */
const itemOpen = ref(false);
const itemSaving = ref(false);
const itemDimensionCode = ref('');
const itemEditing = ref<FocusAssessmentItem>();
const itemForm = reactive<{
  dataSource: string;
  itemKey: string;
  itemName: string;
  promptLevel: string;
  reactionMs?: number;
  remark: string;
  resultLevel?: string;
  rounds?: number;
  taskId?: number | string;
}>({
  dataSource: '2',
  itemKey: '',
  itemName: '',
  promptLevel: '0',
  reactionMs: undefined,
  remark: '',
  resultLevel: undefined,
  rounds: undefined,
  taskId: undefined,
});

const itemDimension = computed(() =>
  dimensions.value.find((d) => d.dimensionCode === itemDimensionCode.value),
);
const itemTaskOptions = computed(() => {
  const dim = itemDimension.value;
  if (!dim) return [];
  const options = dim.tasks
    .filter((t) => t.status === '1')
    .map((t) => ({
      label: `${t.taskName}（${t.taskCode} · v${t.version} · 权重 ${displayValue(t.weight)}）`,
      value: t.id,
    }));
  const editing = itemEditing.value;
  if (
    editing?.taskId !== undefined &&
    !options.some((o) => String(o.value) === String(editing.taskId))
  ) {
    options.push({
      label: `${editing.taskName ?? '历史任务'}（${editing.taskCode ?? '-'} · v${editing.taskVersion ?? '-'}）`,
      value: editing.taskId,
    });
  }
  return options;
});

function hasActiveTask(dim: FocusAssessmentDimension) {
  return dim.tasks.some((t) => t.status === '1');
}

function openItem(dim: FocusAssessmentDimension, item?: FocusAssessmentItem) {
  itemDimensionCode.value = dim.dimensionCode;
  itemEditing.value = item;
  itemForm.itemKey = item?.itemKey ?? '';
  itemForm.itemName = item?.itemName ?? '';
  itemForm.resultLevel = item?.resultLevel;
  itemForm.promptLevel = item?.promptLevel ?? '0';
  itemForm.reactionMs = item?.reactionMs;
  itemForm.rounds = item?.rounds;
  itemForm.dataSource = item?.dataSource ?? '2';
  itemForm.remark = item?.remark ?? '';
  itemForm.taskId =
    item?.taskId ?? dim.tasks.find((task) => task.status === '1')?.id;
  itemOpen.value = true;
}

async function submitItem() {
  if (!itemForm.taskId) {
    message.warning('请选择评估任务');
    return;
  }
  if (!itemForm.itemName.trim()) {
    message.warning('请填写表现项名称');
    return;
  }
  if (!itemForm.resultLevel) {
    message.warning('请选择结果等级');
    return;
  }
  const payload: FocusAssessmentItemForm = {
    dataSource: itemForm.dataSource,
    itemKey: itemForm.itemKey.trim() || undefined,
    itemName: itemForm.itemName.trim(),
    promptLevel: itemForm.promptLevel || '0',
    reactionMs: itemForm.reactionMs ?? undefined,
    remark: itemForm.remark.trim() || undefined,
    resultLevel: itemForm.resultLevel,
    rounds: itemForm.rounds ?? undefined,
    taskId: itemForm.taskId,
  };
  itemSaving.value = true;
  try {
    await saveFocusAssessmentItemApi(assessmentId.value, payload);
    message.success(itemEditing.value ? '表现项已更新' : '表现项已保存');
    itemOpen.value = false;
    await loadDetail();
  } finally {
    itemSaving.value = false;
  }
}

function confirmDeleteItem(item: FocusAssessmentItem) {
  const itemId = item.id;
  if (itemId === undefined) return;
  Modal.confirm({
    content: `确认删除表现项「${item.itemName ?? ''}」？删除后该维度覆盖情况会重新计算。`,
    okButtonProps: { danger: true },
    okText: '确认删除',
    title: '删除表现项',
    onOk: async () => {
      await deleteFocusAssessmentItemApi(itemId);
      message.success('表现项已删除');
      await loadDetail();
    },
  });
}

/* ===== 提交复核 ===== */
function handleSubmit() {
  if (missingDimensions.value.length > 0) {
    Modal.warning({
      content: `以下维度尚未完成评估：${missingDimensions.value
        .map((d) => d.dimensionName)
        .join(
          '、',
        )}。每个维度至少录入 1 条有效表现项（结果等级 1 / 2 / 3；未能完成请选择 3）。`,
      title: '尚有维度未完成评估',
    });
    return;
  }
  Modal.confirm({
    content:
      '提交后将按维度权重汇总得分并锁定明细，由复核人确认通过或退回修改。确认提交？',
    okText: '确认提交',
    title: '提交复核',
    onOk: async () => {
      await submitFocusAssessmentApi(assessmentId.value);
      message.success('已提交复核');
      await loadDetail();
    },
  });
}

/* ===== 复核 ===== */
const reviewOpen = ref(false);
const reviewPass = ref(true);
const reviewComment = ref('');
const reviewSaving = ref(false);
const reviewTitle = computed(() =>
  reviewPass.value ? '复核通过' : '退回修改',
);

function openReview(pass: boolean) {
  reviewPass.value = pass;
  reviewComment.value = '';
  reviewOpen.value = true;
}

async function submitReview() {
  const comment = reviewComment.value.trim();
  if (!reviewPass.value && !comment) {
    message.warning('退回修改须填写复核原因');
    return;
  }
  reviewSaving.value = true;
  try {
    await reviewFocusAssessmentApi(assessmentId.value, {
      comment: comment || undefined,
      pass: reviewPass.value,
    });
    message.success(
      reviewPass.value ? '复核通过，评估已完成' : '已退回评估人修改',
    );
    reviewOpen.value = false;
    await loadDetail();
  } finally {
    reviewSaving.value = false;
  }
}

/* ===== 作废 ===== */
const invalidateOpen = ref(false);
const invalidateReason = ref('');
const invalidateSaving = ref(false);

function openInvalidate() {
  invalidateReason.value = '';
  invalidateOpen.value = true;
}

async function submitInvalidate() {
  const reason = invalidateReason.value.trim();
  if (!reason) {
    message.warning('请填写作废原因');
    return;
  }
  invalidateSaving.value = true;
  try {
    await invalidateFocusAssessmentApi(assessmentId.value, { reason });
    message.success('评估已作废');
    invalidateOpen.value = false;
    router.push('/focus/assessment/index');
  } finally {
    invalidateSaving.value = false;
  }
}

function backToList() {
  router.push('/focus/assessment/index');
}

onMounted(async () => {
  await loadDetail();
});
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="backToList">返回列表</Button>
      <span class="ml-2 text-base font-medium">
        {{
          detail
            ? `${detail.assessmentNo} · ${detail.childName ?? ''}`
            : '评估详情'
        }}
      </span>
      <BaseStatusTag
        v-if="detail"
        class="ml-2"
        :text="statusText(detail.status)"
        :tone="ASSESS_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
      />
      <Button class="ml-2" @click="loadDetail">刷新</Button>
      <template v-if="detail">
        <Button
          v-if="isInProgress && canSubmit"
          class="ml-2"
          type="primary"
          @click="handleSubmit"
        >
          提交复核
        </Button>
        <template v-if="isPendingReview && canReview">
          <Button class="ml-2" type="primary" @click="openReview(true)">
            复核通过
          </Button>
          <Button class="ml-2" danger @click="openReview(false)">
            退回修改
          </Button>
        </template>
        <Button
          v-if="canInvalidate && !isVoid"
          class="ml-2"
          danger
          @click="openInvalidate"
        >
          作废
        </Button>
      </template>
    </div>

    <Spin :spinning="loading">
      <div v-if="detail" class="assess-detail">
        <Alert
          v-if="!isCalibrated"
          message="阈值版本未校准：当前仅展示维度得分与总分，不输出表现分级 / 诊断结论"
          show-icon
          type="warning"
        />
        <Alert
          v-else-if="!isDone"
          message="评估尚未完成复核：分级与表现分布结论在复核通过后展示"
          show-icon
          type="info"
        />
        <Alert
          v-if="isVoid"
          message="该评估已作废，仅供追溯查看"
          show-icon
          type="error"
        />
        <Alert
          v-if="isInProgress && !canEdit && !canSubmit"
          message="当前账号仅可查看评估，录入与提交需评估编辑 / 提交权限"
          show-icon
          type="info"
        />

        <div class="assess-card">
          <div class="assess-card__head">
            <h3 class="assess-card__title">基本信息</h3>
            <span v-if="detail.frameworkVersion" class="assess-code">
              框架 {{ detail.frameworkVersion }}
            </span>
          </div>
          <Descriptions :column="3" bordered size="small">
            <DescriptionsItem label="评估编号">
              {{ detail.assessmentNo ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="儿童姓名">
              {{ detail.childName ?? '-' }}
              <span v-if="detail.childNo" class="assess-sub">
                （{{ detail.childNo }}）
              </span>
            </DescriptionsItem>
            <DescriptionsItem label="评估类型">
              {{ typeText(detail.assessType) }}
            </DescriptionsItem>
            <DescriptionsItem label="评估日期">
              {{ detail.assessDate ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="评估人">
              {{ detail.assessorName ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="数据来源">
              {{ dataSourceText(detail.dataSource) }}
            </DescriptionsItem>
            <DescriptionsItem label="状态">
              <BaseStatusTag
                :text="statusText(detail.status)"
                :tone="ASSESS_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
              />
            </DescriptionsItem>
            <DescriptionsItem label="阈值版本">
              <span
                v-if="
                  detail.thresholdVersionName || detail.thresholdVersionCode
                "
              >
                {{ detail.thresholdVersionName || detail.thresholdVersionCode }}
              </span>
              <span v-else>-</span>
              <BaseStatusTag
                v-if="detail.thresholdVersionId"
                class="ml-1"
                :text="isCalibrated ? '已校准' : '未校准'"
                :tone="isCalibrated ? 'green' : 'amber'"
              />
            </DescriptionsItem>
            <DescriptionsItem label="框架版本">
              {{ detail.frameworkVersion ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="发起时间">
              {{ detail.startTime ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="提交时间">
              {{ detail.submitTime ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="复核人">
              {{ detail.reviewerName ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="复核时间">
              {{ detail.reviewTime ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="复核意见" :span="2">
              {{ detail.reviewComment || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="备注" :span="3">
              {{ detail.remark || '-' }}
            </DescriptionsItem>
          </Descriptions>
        </div>

        <div class="assess-card">
          <div class="assess-card__head">
            <h3 class="assess-card__title">评估结果</h3>
            <span class="assess-section-hint">
              维度覆盖 {{ coveredDimensionCount }} / {{ dimensions.length }}
            </span>
          </div>
          <div class="assess-result-grid">
            <div class="assess-result-item">
              <span class="assess-result-label">总分</span>
              <span class="assess-result-value">
                {{ displayValue(detail.totalScore) }}
              </span>
              <span class="assess-result-hint">
                维度得分合计（母版权重满分 100）
              </span>
            </div>
            <div class="assess-result-item">
              <span class="assess-result-label">表现分布</span>
              <span class="assess-result-value">
                {{ detail.distributionLabel || '待提交后生成' }}
              </span>
              <span class="assess-result-hint"> 按总分与阈值版本区间定位 </span>
            </div>
            <div class="assess-result-item">
              <span class="assess-result-label">分级结论</span>
              <span class="assess-result-value">
                {{
                  detail.gradeLabel ||
                  (isCalibrated ? '复核通过后生成' : '阈值未校准，不予分级')
                }}
              </span>
              <span class="assess-result-hint">
                仅已完成复核且阈值已校准的输出分级
              </span>
            </div>
          </div>
          <Descriptions
            v-if="detail.strengths || detail.concerns || detail.observationNote"
            :column="1"
            bordered
            size="small"
          >
            <DescriptionsItem v-if="detail.strengths" label="优势表现">
              {{ detail.strengths }}
            </DescriptionsItem>
            <DescriptionsItem v-if="detail.concerns" label="关注领域">
              {{ detail.concerns }}
            </DescriptionsItem>
            <DescriptionsItem v-if="detail.observationNote" label="观察记录">
              {{ detail.observationNote }}
            </DescriptionsItem>
          </Descriptions>
        </div>

        <div v-if="isDone" class="assess-card">
          <div class="assess-card__head">
            <div class="assess-report-title">
              <h3 class="assess-card__title">评估报告</h3>
              <span class="assess-sub">
                报告数据取自已复核锁定评估，儿童姓名脱敏展示
              </span>
            </div>
            <div class="assess-report-actions">
              <Button v-if="canCompare" @click="goCompare">复评对比</Button>
              <Button
                v-if="canExport"
                :loading="exporting"
                type="primary"
                @click="doExportReport"
              >
                导出报告 PDF
              </Button>
            </div>
          </div>
          <Spin :spinning="reportLoading">
            <div v-if="report" class="assess-report">
              <Alert :message="report.disclaimer" show-icon type="info" />
              <Descriptions :column="3" bordered size="small">
                <DescriptionsItem label="儿童信息">
                  {{ report.childNameMask || '-' }}
                  <span v-if="report.childNo" class="assess-sub">
                    （{{ report.childNo }}）
                  </span>
                </DescriptionsItem>
                <DescriptionsItem label="评估类型">
                  {{ typeText(report.assessType) }}
                </DescriptionsItem>
                <DescriptionsItem label="评估日期">
                  {{ report.assessDate ?? '-' }}
                </DescriptionsItem>
                <DescriptionsItem label="评估人">
                  {{ report.assessorName || '-' }}
                </DescriptionsItem>
                <DescriptionsItem label="复核人">
                  {{ report.reviewerName || '-' }}
                </DescriptionsItem>
                <DescriptionsItem label="复核时间">
                  {{ report.reviewTime || '-' }}
                </DescriptionsItem>
                <DescriptionsItem label="阈值版本">
                  {{
                    report.thresholdVersionName ||
                    report.thresholdVersionCode ||
                    '-'
                  }}
                  <BaseStatusTag
                    v-if="report.thresholdVersionId"
                    class="ml-1"
                    :text="
                      report.thresholdCalibrated === '1' ? '已校准' : '未校准'
                    "
                    :tone="
                      report.thresholdCalibrated === '1' ? 'green' : 'amber'
                    "
                  />
                </DescriptionsItem>
                <DescriptionsItem label="分级结论">
                  {{ report.gradeLabel || '阈值未校准，不予分级' }}
                </DescriptionsItem>
                <DescriptionsItem label="数据来源">
                  <BaseStatusTag
                    v-for="src in report.dataSourceLegend ?? []"
                    :key="src"
                    :text="src"
                    class="mr-1"
                    tone="teal"
                  />
                </DescriptionsItem>
              </Descriptions>

              <div class="assess-report-body">
                <div class="assess-report-radar">
                  <AssessmentRadarChart
                    :labels="reportRadarLabels"
                    :raw-texts="reportRadarRawTexts"
                    :series="reportRadarSeries"
                  />
                </div>
                <div class="assess-report-dims">
                  <div
                    v-for="dim in report.dimensions"
                    :key="dim.dimensionCode"
                    class="assess-report-dim-row"
                  >
                    <div class="assess-report-dim-head">
                      <span class="assess-code">
                        {{ dim.dimensionCode }}
                      </span>
                      <span class="assess-report-dim-name">
                        {{ dim.dimensionName }}
                      </span>
                      <span class="assess-report-dim-score">
                        {{ dimensionScoreText(dim) }}
                      </span>
                    </div>
                    <div class="assess-sub">
                      得分率 {{ dimensionRatioText(dim) }} · 独立
                      {{ dim.independentCount ?? 0 }} / 提示
                      {{ dim.promptedCount ?? 0 }} / 未能完成
                      {{ dim.failedCount ?? 0 }} / 未评估
                      {{ dim.notEvaluatedCount ?? 0 }}
                    </div>
                  </div>
                </div>
              </div>

              <Descriptions :column="1" bordered size="small">
                <DescriptionsItem label="优势项（中性措辞）">
                  {{ report.strengths || '-' }}
                </DescriptionsItem>
                <DescriptionsItem label="关注项（中性措辞）">
                  {{ report.concerns || '-' }}
                </DescriptionsItem>
                <DescriptionsItem
                  v-if="report.observationNote"
                  label="专业观察补充"
                >
                  {{ report.observationNote }}
                </DescriptionsItem>
                <DescriptionsItem label="专业观察记录">
                  <div
                    v-if="(report.observations ?? []).length === 0"
                    class="assess-sub"
                  >
                    本次评估未录入明细观察备注
                  </div>
                  <div
                    v-for="obs in report.observations ?? []"
                    :key="`${obs.dimensionCode}-${obs.itemKey}`"
                    class="assess-obs-item"
                  >
                    <div class="assess-obs-meta">
                      <BaseStatusTag
                        :text="obs.dimensionName || '-'"
                        tone="blue"
                      />
                      <span>{{ obs.itemName || '-' }}</span>
                      <BaseStatusTag
                        :text="obs.dataSourceLabel || '-'"
                        tone="teal"
                      />
                      <span class="assess-sub">
                        {{ obs.recorderName || '-' }} ·
                        {{ obs.recordTime || '-' }}
                      </span>
                    </div>
                    <div>{{ obs.remark || '-' }}</div>
                  </div>
                </DescriptionsItem>
              </Descriptions>
            </div>
            <div v-else class="assess-empty">
              评估报告暂不可用，请确认阈值版本与评估状态后刷新重试
            </div>
          </Spin>
        </div>

        <div class="assess-section-head">
          <h3 class="assess-section-title">维度表现明细</h3>
          <span class="assess-section-hint">
            {{
              isInProgress
                ? `尚有 ${missingDimensions.length} 个维度未完成评估`
                : '维度卡片按母版顺序展示任务配置与已录入表现项'
            }}
          </span>
        </div>

        <div class="assess-dim-list">
          <div
            v-for="dim in dimensions"
            :key="dim.dimensionCode"
            class="assess-dim-card"
          >
            <div class="assess-dim-head">
              <div class="assess-dim-main">
                <h4 class="assess-dim-title">
                  <span class="assess-code">{{ dim.dimensionCode }}</span>
                  <span>{{ dim.dimensionName }}</span>
                </h4>
                <span v-if="dim.description" class="assess-sub">
                  {{ dim.description }}
                </span>
              </div>
              <div class="assess-dim-meta">
                <BaseStatusTag
                  :text="isDimensionCovered(dim) ? '已覆盖' : '未完成'"
                  :tone="isDimensionCovered(dim) ? 'green' : 'amber'"
                />
                <BaseStatusTag
                  :text="`维度得分 ${displayValue(dim.score)}`"
                  tone="blue"
                />
              </div>
            </div>

            <div class="assess-task-list">
              <div
                v-for="task in dim.tasks"
                :key="`${task.id}-${task.version}`"
                class="assess-task"
              >
                <div class="assess-task-title">
                  <span>{{ task.taskName }}</span>
                  <span class="assess-code">{{ task.taskCode }}</span>
                  <span class="assess-sub">v{{ task.version }}</span>
                  <span class="assess-sub">
                    {{ weightText(task.weight) }}
                  </span>
                  <BaseStatusTag
                    v-if="task.status !== '1'"
                    text="已停用"
                    tone="red"
                  />
                </div>
                <p v-if="task.guideText" class="assess-task-guide">
                  指导语：{{ task.guideText }}
                </p>
                <div class="assess-task-meta">
                  <span>结果选项 {{ task.resultOptions || '-' }}</span>
                  <span>计分规则 {{ task.scoreRule || 'LEVEL' }}</span>
                  <span v-if="task.levelCode">等级 {{ task.levelCode }}</span>
                </div>
              </div>
            </div>

            <Table
              :columns="itemColumns"
              :data-source="dim.items ?? []"
              :locale="{ emptyText: ITEM_EMPTY_TEXT }"
              :pagination="false"
              :scroll="{ x: 860 }"
              row-key="id"
              size="small"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.dataIndex === 'itemName'">
                  <span>{{ record.itemName }}</span>
                  <div v-if="record.remark" class="assess-sub">
                    {{ record.remark }}
                  </div>
                </template>
                <template v-else-if="column.dataIndex === 'itemKey'">
                  <span class="assess-code">{{ record.itemKey }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'resultLevel'">
                  <BaseStatusTag
                    :text="resultText(record.resultLevel)"
                    :tone="resultTone(record.resultLevel)"
                  />
                </template>
                <template v-else-if="column.dataIndex === 'promptLevel'">
                  {{ promptText(record.promptLevel) }}
                </template>
                <template v-else-if="column.dataIndex === 'reactionMs'">
                  {{ reactionText(record) }}
                </template>
                <template v-else-if="column.dataIndex === 'rounds'">
                  {{ roundsText(record) }}
                </template>
                <template v-else-if="column.dataIndex === 'score'">
                  {{ displayValue(record.score) }}
                </template>
                <template v-else-if="column.dataIndex === 'recorderName'">
                  {{ record.recorderName || '-' }}
                </template>
                <template v-else-if="column.key === 'action'">
                  <Button
                    size="small"
                    type="link"
                    @click="openItem(dim, record)"
                  >
                    编辑
                  </Button>
                  <Button
                    danger
                    size="small"
                    type="link"
                    @click="confirmDeleteItem(record)"
                  >
                    删除
                  </Button>
                </template>
              </template>
            </Table>

            <div v-if="canOperateItems" class="assess-dim-actions">
              <Button
                :disabled="!hasActiveTask(dim)"
                size="small"
                type="dashed"
                @click="openItem(dim)"
              >
                + 添加表现项
              </Button>
              <span v-if="!hasActiveTask(dim)" class="assess-sub">
                该维度暂无启用任务，无法录入明细
              </span>
            </div>
          </div>
        </div>
      </div>
      <div v-else-if="!loading" class="assess-empty">
        评估不存在或当前账号无权查看
      </div>
    </Spin>

    <!-- 表现项弹窗 -->
    <Modal
      v-model:open="itemOpen"
      :confirm-loading="itemSaving"
      :title="
        itemEditing
          ? `编辑表现项 · ${itemDimension?.dimensionName ?? ''}`
          : `添加表现项 · ${itemDimension?.dimensionName ?? ''}`
      "
      :width="620"
      @ok="submitItem"
    >
      <Form :label-col="{ span: 5 }" layout="horizontal">
        <FormItem label="评估任务" required>
          <Select
            v-model:value="itemForm.taskId"
            :options="itemTaskOptions"
            placeholder="请选择该维度下的评估任务"
          />
        </FormItem>
        <FormItem label="项标识">
          <Input
            v-model:value="itemForm.itemKey"
            :disabled="!!itemEditing"
            :maxlength="50"
            placeholder="留空由系统按任务自动生成（如 TASK:001）"
          />
        </FormItem>
        <FormItem label="表现项名称" required>
          <Input
            v-model:value="itemForm.itemName"
            :maxlength="100"
            placeholder="如：独立完成卡片分类 3 轮"
          />
        </FormItem>
        <FormItem label="结果等级" required>
          <Select
            v-model:value="itemForm.resultLevel"
            :options="RESULT_LEVEL_OPTIONS"
            placeholder="请选择结果等级"
          />
        </FormItem>
        <FormItem label="提示等级">
          <Select
            v-model:value="itemForm.promptLevel"
            :options="PROMPT_LEVEL_OPTIONS"
          />
        </FormItem>
        <FormItem label="反应时（ms）">
          <InputNumber
            v-model:value="itemForm.reactionMs"
            :min="0"
            :precision="0"
            class="w-full"
            placeholder="可选，如 1200"
          />
        </FormItem>
        <FormItem label="轮次">
          <InputNumber
            v-model:value="itemForm.rounds"
            :min="0"
            :precision="0"
            class="w-full"
            placeholder="可选，记录完成轮次"
          />
        </FormItem>
        <FormItem label="数据来源">
          <Select
            v-model:value="itemForm.dataSource"
            :options="DATA_SOURCE_OPTIONS"
          />
        </FormItem>
        <FormItem label="备注">
          <Textarea
            v-model:value="itemForm.remark"
            :maxlength="500"
            :rows="2"
            placeholder="可选，现场观察说明"
          />
        </FormItem>
      </Form>
      <Alert
        message="计分口径：独立完成系数 1.00、提示下完成系数 0.60、未能完成 0、未评估不参与；同任务多条有效明细取系数平均后乘以权重。"
        show-icon
        type="info"
      />
    </Modal>

    <!-- 复核弹窗 -->
    <Modal
      v-model:open="reviewOpen"
      :confirm-loading="reviewSaving"
      :ok-button-props="{ danger: !reviewPass }"
      :title="reviewTitle"
      :width="520"
      @ok="submitReview"
    >
      <Alert
        :message="
          reviewPass
            ? '通过后评估状态变为已完成；若阈值版本已校准，将展示分级结论。'
            : '退回后评估回到进行中，评估人可继续修改明细并重新提交。'
        "
        show-icon
        :type="reviewPass ? 'info' : 'warning'"
      />
      <Form class="mt-3" layout="vertical">
        <FormItem
          :label="reviewPass ? '复核意见（可选）' : '退回原因（必填）'"
          :required="!reviewPass"
        >
          <Textarea
            v-model:value="reviewComment"
            :maxlength="500"
            :rows="3"
            :placeholder="
              reviewPass
                ? '如：评估过程规范，同意结论'
                : '请说明需补充或修正的内容'
            "
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 作废弹窗 -->
    <Modal
      v-model:open="invalidateOpen"
      :confirm-loading="invalidateSaving"
      :ok-button-props="{ danger: true }"
      ok-text="确认作废"
      title="作废评估"
      :width="500"
      @ok="submitInvalidate"
    >
      <Alert
        message="作废后评估将从列表与详情中移除；已被在训计划或已生成报告引用的评估不可作废。"
        show-icon
        type="warning"
      />
      <Form class="mt-3" layout="vertical">
        <FormItem label="作废原因（必填）" required>
          <Textarea
            v-model:value="invalidateReason"
            :maxlength="500"
            :rows="3"
            placeholder="请填写作废原因，便于审计追溯"
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 评估报告导出结果弹窗 -->
    <Modal
      v-model:open="exportOpen"
      :footer="null"
      title="评估报告已生成"
      width="560px"
    >
      <Alert
        class="mb-3"
        message="导出已写入审计（action=export）；下载链接为临时预签名链接，15 分钟内有效，请勿转发。"
        show-icon
        type="success"
      />
      <div class="mb-2">
        <span class="text-gray-500">文件名：</span>
        {{ exportResult?.fileName }}
      </div>
      <div class="mb-2 break-all">
        <span class="text-gray-500">水印：</span>
        {{ exportResult?.watermark }}
      </div>
      <div class="mb-4"><span class="text-gray-500">有效期：</span>15 分钟</div>
      <Button
        v-if="exportResult?.url"
        :href="exportResult.url"
        target="_blank"
        type="primary"
      >
        下载评估报告 PDF
      </Button>
    </Modal>
  </BasePage>
</template>

<style scoped>
.assess-detail {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.assess-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.assess-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
}

.assess-card__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-result-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: var(--base-space-3);
}

.assess-result-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--base-space-3);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.assess-result-label {
  font-size: 12px;
  color: var(--base-muted);
}

.assess-result-value {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-result-hint {
  font-size: 12px;
  color: var(--base-muted);
}

.assess-section-head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
}

.assess-section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-section-hint {
  font-size: 12px;
  color: var(--base-muted);
}

.assess-sub {
  font-size: 12px;
  font-weight: 400;
  color: var(--base-muted);
}

.assess-code {
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.assess-dim-list {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.assess-dim-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.assess-dim-head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: flex-start;
  justify-content: space-between;
}

.assess-dim-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.assess-dim-title {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-dim-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.assess-task-list {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.assess-task {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--base-space-3);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.assess-task-title {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-task-guide {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-muted);
}

.assess-task-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  font-size: 12px;
  color: var(--base-muted);
}

.assess-dim-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: flex-end;
}

.assess-empty {
  padding: var(--base-space-5);
  font-size: 13px;
  color: var(--base-muted);
  text-align: center;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.assess-report-title {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
}

.assess-report-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
}

.assess-report {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
}

.assess-report-body {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) minmax(280px, 1.2fr);
  gap: var(--base-space-4);
  align-items: center;
}

.assess-report-dims {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.assess-report-dim-row {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--base-space-2) var(--base-space-3);
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.assess-report-dim-head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.assess-report-dim-name {
  flex: 1;
  min-width: 80px;
  font-size: 13px;
  font-weight: 600;
  color: var(--base-ink);
}

.assess-report-dim-score {
  font-size: 13px;
  font-weight: 600;
  color: var(--base-primary-700);
}

.assess-obs-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 6px 0;
  border-bottom: 1px dashed var(--base-line);
}

.assess-obs-item:last-child {
  border-bottom: none;
}

.assess-obs-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

@media (max-width: 900px) {
  .assess-report-body {
    grid-template-columns: 1fr;
  }
}
</style>
