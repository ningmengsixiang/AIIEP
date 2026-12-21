<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusStageReview,
  FocusStageReviewDetail,
  FocusStageReviewItem,
} from '#/api/focus/stageReview';

import { computed, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  RadioButton,
  RadioGroup,
  Spin,
  Tag,
  Textarea,
} from 'ant-design-vue';

import {
  auditFocusStageReviewApi,
  createFocusStageReviewApi,
  getFocusStageReviewDetailApi,
  getFocusStageReviewListApi,
  invalidateFocusStageReviewApi,
  rateFocusStageReviewItemApi,
  reviseFocusStageReviewApi,
  submitFocusStageReviewApi,
} from '#/api/focus/stageReview';

defineOptions({ name: 'FocusStageReviewPage' });

const REVIEW_STATUS_FALLBACK: Record<string, string> = {
  '0': '待评',
  '1': '待复核',
  '2': '已确认',
  '3': '已作废',
};
const REVIEW_STATUS_TONE: Record<string, BaseTone> = {
  '0': 'orange',
  '1': 'blue',
  '2': 'green',
  '3': 'red',
};
const ACHIEVE_LABELS: Record<string, string> = {
  '1': '达成',
  '2': '部分达成',
  '3': '未达成',
  '4': '不再适用',
};
const ACHIEVE_TONE: Record<string, string> = {
  '1': 'green',
  '2': 'blue',
  '3': 'red',
  '4': 'default',
};
const ACHIEVE_OPTIONS = [
  { label: '达成', value: '1' },
  { label: '部分达成', value: '2' },
  { label: '未达成', value: '3' },
  { label: '不再适用', value: '4' },
];
const STATUS_OPTIONS = [
  { label: '待评', value: '0' },
  { label: '待复核', value: '1' },
  { label: '已确认', value: '2' },
  { label: '已作废', value: '3' },
];

interface ReviewRow {
  achieveLevel?: string;
  basis: string;
  item: FocusStageReviewItem;
  suggestion: string;
}

interface StatusAlert {
  message: string;
  type: 'error' | 'info' | 'success' | 'warning';
}

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canCreate = computed(() => hasPerm('focus:stageReview:create'));
const canRate = computed(() => hasPerm('focus:stageReview:rate'));
const canSubmit = computed(() => hasPerm('focus:stageReview:submit'));
const canAudit = computed(() => hasPerm('focus:stageReview:audit'));
const canRevise = computed(() => hasPerm('focus:plan:revise'));

function queryText(key: string) {
  const value = route.query[key];
  return typeof value === 'string' && value.length > 0 ? value : undefined;
}
function statusText(value?: string) {
  return REVIEW_STATUS_FALLBACK[value ?? ''] || value || '-';
}
function rateText(value?: null | number | string) {
  if (value === null || value === undefined || value === '') return '-';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  return `${num.toFixed(2)}%`;
}

const refreshKey = ref(0);
const detailId = computed(() => queryText('id'));
const routePlanId = computed(() => queryText('planId'));
const resolving = ref(!queryText('id') && Boolean(queryText('planId')));
let resolvingPlan = false;

/* ===== 列表模式 ===== */
const listFormOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入评量编号' },
      defaultValue: queryText('reviewNo'),
      fieldName: 'reviewNo',
      label: '评量编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童姓名' },
      defaultValue: queryText('childName'),
      fieldName: 'childName',
      label: '儿童姓名',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部',
      },
      defaultValue: queryText('status'),
      fieldName: 'status',
      label: '评量状态',
    },
  ],
  submitOnEnter: true,
}));

const listGridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'reviewNo',
      slots: { default: 'reviewNo' },
      title: '评量编号',
      width: 150,
    },
    { field: 'childName', title: '儿童姓名', width: 110 },
    { field: 'planNo', title: '计划编号', width: 150 },
    {
      field: 'planVersion',
      slots: { default: 'planVersion' },
      title: '版本',
      width: 80,
    },
    { field: 'reviewDate', title: '评量日期', width: 110 },
    { field: 'reviewerName', title: '评量人', width: 110 },
    {
      field: 'progress',
      slots: { default: 'progress' },
      title: '评量进度',
      width: 100,
    },
    {
      field: 'overallRate',
      slots: { default: 'overallRate' },
      title: '达成率（参考）',
      width: 120,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'auditorName', title: '复核人', width: 110 },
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
      query: async ({ page }, formValues) => {
        const values = { ...formValues };
        const planId = queryText('planId');
        if (!values.planId && planId) values.planId = planId;
        return await getFocusStageReviewListApi(page, values);
      },
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function goDetail(row: FocusStageReview) {
  router.push({
    path: '/focus/plan/review',
    query: { id: String(row.id), planId: String(row.planId ?? '') },
  });
}

async function resolvePlanReview(planId: string) {
  if (resolvingPlan) return;
  resolvingPlan = true;
  resolving.value = true;
  try {
    const res = await getFocusStageReviewListApi(
      { currentPage: 1, pageSize: 20 },
      { planId },
    );
    const active = res.items.find((item) =>
      ['0', '1', '2'].includes(item.status ?? ''),
    );
    if (active) {
      await router.replace({
        path: '/focus/plan/review',
        query: { id: String(active.id), planId },
      });
      return;
    }
    if (canCreate.value) {
      const newId = await createFocusStageReviewApi({ planId });
      if (newId !== undefined && newId !== null && newId !== '') {
        message.success('已为当前计划生成阶段评量表');
        await router.replace({
          path: '/focus/plan/review',
          query: { id: String(newId), planId },
        });
        return;
      }
      message.warning('未能获取新生成的阶段评量表编号');
      return;
    }
    if (res.items.length > 0 && res.items[0]) {
      await router.replace({
        path: '/focus/plan/review',
        query: { id: String(res.items[0].id), planId },
      });
      return;
    }
    message.warning('当前计划暂无阶段评量，且当前账号无发起权限');
  } catch {
    // 请求层已提示具体错误（如计划状态不允许发起、同版本已存在等）
  } finally {
    resolvingPlan = false;
    resolving.value = false;
  }
}

/* ===== 详情与评量工作区 ===== */
const detail = ref<FocusStageReviewDetail | null>(null);
const detailLoading = ref(false);
const detailMissing = ref(false);
const rows = ref<ReviewRow[]>([]);
const submitComment = ref('');
let detailSeq = 0;

async function loadDetail(id: string) {
  const seq = ++detailSeq;
  detailLoading.value = true;
  detailMissing.value = false;
  try {
    const data = await getFocusStageReviewDetailApi(id);
    if (seq !== detailSeq) return;
    detail.value = data;
    rows.value = (data.items ?? []).map((item) => ({
      achieveLevel: item.achieveLevel ? String(item.achieveLevel) : undefined,
      basis: item.basis ?? '',
      item,
      suggestion: item.suggestion ?? '',
    }));
    submitComment.value = data.comment ?? '';
  } catch {
    if (seq !== detailSeq) return;
    detail.value = null;
    detailMissing.value = true;
    rows.value = [];
  } finally {
    if (seq === detailSeq) detailLoading.value = false;
  }
}

watch(
  detailId,
  (id) => {
    if (id) {
      void loadDetail(id);
    } else {
      detailSeq += 1;
      detail.value = null;
      rows.value = [];
      detailMissing.value = false;
      detailLoading.value = false;
      refreshKey.value += 1;
    }
  },
  { immediate: true },
);

watch(
  [detailId, routePlanId],
  ([id, planId]) => {
    if (!id && planId) {
      void resolvePlanReview(planId);
    }
  },
  { immediate: true },
);

const editable = computed(() => detail.value?.status === '0' && canRate.value);
const ratedCount = computed(
  () => rows.value.filter((row) => Boolean(row.achieveLevel)).length,
);
const statusAlert = computed<StatusAlert>(() => {
  const status = detail.value?.status;
  if (status === '0') {
    return {
      message:
        '请逐条选择达成程度并填写评量依据。达成程度无默认值，系统不会预设「达成」；全部评量项填写完成后提交复核。',
      type: 'info',
    };
  }
  if (status === '1') {
    return {
      message:
        '评量表已提交复核，待复核期间评量项不可修改；复核人可复核通过或退回修改。',
      type: 'warning',
    };
  }
  if (status === '2') {
    return {
      message:
        '复核已通过：总体达成率为系统参考值，仅作教学与康复训练参考，不构成医学诊断；可一键带入修订生成新版计划草稿（旧版本保留）。',
      type: 'success',
    };
  }
  if (status === '3') {
    return {
      message:
        '该评量表已作废，不再参与达成率计算；如仍需评量，可在当前计划版本重新发起。',
      type: 'error',
    };
  }
  return { message: '', type: 'info' };
});

function snapshotSummary(row: ReviewRow) {
  const snapshot = row.item.dataSnapshot;
  if (!snapshot) return [];
  const lines: string[] = [];
  const push = (label: string, key: string, suffix = '') => {
    const value = snapshot[key];
    if (value !== null && value !== undefined && String(value) !== '') {
      lines.push(`${label}：${String(value)}${suffix}`);
    }
  };
  push('基线', 'baselineValue');
  push('目标值', 'targetValue');
  push('测量方式', 'measureMethod');
  push('频次', 'measureFreq');
  push('训练次数', 'trainingCount', ' 次');
  push('训练时长', 'trainingMinutes', ' 分钟');
  const start = snapshot.goalStartDate ? String(snapshot.goalStartDate) : '';
  const end = snapshot.goalEndDate ? String(snapshot.goalEndDate) : '';
  if (start || end) {
    lines.push(`目标周期：${start || '-'} ~ ${end || '-'}`);
  }
  if (lines.length === 0) {
    lines.push('快照数据为空');
  }
  return lines;
}

/* ===== 保存 / 提交复核 ===== */
const savingItems = ref(false);
const submitting = ref(false);

async function saveAll(silent = false) {
  if (!detail.value) return false;
  if (!canRate.value) {
    if (!silent) message.warning('当前账号无评量录入权限');
    return false;
  }
  const payloads = [];
  for (const row of rows.value) {
    const achieveLevel = row.achieveLevel ?? '';
    if (!achieveLevel) continue;
    const basis = row.basis.trim();
    if (!basis) {
      message.warning(
        `请填写「${row.item.goalDesc || row.item.goalNo || '评量项'}」的评量依据`,
      );
      return false;
    }
    payloads.push({
      achieveLevel,
      basis,
      goalId: row.item.goalId,
      suggestion: row.suggestion.trim() || undefined,
    });
  }
  if (payloads.length === 0) {
    if (!silent) message.warning('请先为至少一项选择达成程度');
    return false;
  }
  const reviewId = detail.value.id;
  savingItems.value = true;
  try {
    for (const payload of payloads) {
      await rateFocusStageReviewItemApi(reviewId, payload);
    }
    if (!silent) {
      message.success(`已保存 ${payloads.length} 项评量结果`);
    }
    await loadDetail(String(reviewId));
    return true;
  } catch {
    await loadDetail(String(reviewId));
    return false;
  } finally {
    savingItems.value = false;
  }
}

async function submitForAudit() {
  if (!detail.value) return;
  if (rows.value.length === 0) {
    message.warning('该评量表暂无评量项，无法提交复核');
    return;
  }
  const missing = rows.value.find(
    (row) => !row.achieveLevel || !row.basis.trim(),
  );
  if (missing) {
    message.warning(
      `请先完成「${missing.item.goalDesc || missing.item.goalNo || '评量项'}」的达成程度与评量依据`,
    );
    return;
  }
  if (canRate.value) {
    const ok = await saveAll(true);
    if (!ok) return;
  }
  if (!detail.value) return;
  submitting.value = true;
  try {
    await submitFocusStageReviewApi(detail.value.id, {
      comment: submitComment.value.trim() || undefined,
    });
    message.success('已提交复核');
    await loadDetail(String(detail.value.id));
  } catch {
    // 请求层已提示
  } finally {
    submitting.value = false;
  }
}

/* ===== 复核 / 退回 / 作废 / 修订 / 重新发起 ===== */
const auditOpen = ref(false);
const auditPass = ref(true);
const auditComment = ref('');
const auditing = ref(false);

function openAudit(pass: boolean) {
  auditPass.value = pass;
  auditComment.value = '';
  auditOpen.value = true;
}

async function submitAudit() {
  if (!detail.value) return;
  if (!auditPass.value && !auditComment.value.trim()) {
    message.warning('退回修改必须填写复核意见');
    return;
  }
  auditing.value = true;
  try {
    await auditFocusStageReviewApi(detail.value.id, {
      comment: auditComment.value.trim() || undefined,
      pass: auditPass.value,
    });
    message.success(
      auditPass.value
        ? '复核通过，已计算总体达成率（参考值）并联动目标状态'
        : '已退回修改，评量表回到待评状态',
    );
    auditOpen.value = false;
    await loadDetail(String(detail.value.id));
  } catch {
    // 请求层已提示
  } finally {
    auditing.value = false;
  }
}

const invalidateOpen = ref(false);
const invalidateReason = ref('');
const invalidating = ref(false);

function openInvalidate() {
  invalidateReason.value = '';
  invalidateOpen.value = true;
}

async function submitInvalidate() {
  if (!detail.value) return;
  invalidating.value = true;
  try {
    await invalidateFocusStageReviewApi(detail.value.id, {
      reason: invalidateReason.value.trim() || undefined,
    });
    message.success('评量表已作废');
    invalidateOpen.value = false;
    await loadDetail(String(detail.value.id));
  } catch {
    // 请求层已提示
  } finally {
    invalidating.value = false;
  }
}

const reviseOpen = ref(false);
const reviseReason = ref('');
const revising = ref(false);

function openRevise() {
  reviseReason.value = '';
  reviseOpen.value = true;
}

async function submitRevise() {
  if (!detail.value) return;
  revising.value = true;
  try {
    const newPlanId = await reviseFocusStageReviewApi(detail.value.id, {
      reason: reviseReason.value.trim() || undefined,
    });
    if (newPlanId === undefined || newPlanId === null || newPlanId === '') {
      message.error('未返回新版计划草稿编号，请刷新后重试');
      return;
    }
    message.success('已按评量建议生成新版计划草稿，正在打开编辑页');
    reviseOpen.value = false;
    await router.push({
      path: '/focus/plan/edit',
      query: { id: String(newPlanId) },
    });
  } catch {
    // 请求层已提示
  } finally {
    revising.value = false;
  }
}

const recreating = ref(false);

async function recreateReview() {
  if (!detail.value?.planId) return;
  const planId = String(detail.value.planId);
  recreating.value = true;
  try {
    const newId = await createFocusStageReviewApi({ planId });
    if (newId === undefined || newId === null || newId === '') {
      message.error('未获取到新评量表编号');
      return;
    }
    message.success('已重新发起阶段评量');
    await router.replace({
      path: '/focus/plan/review',
      query: { id: String(newId), planId },
    });
  } catch {
    // 请求层已提示（如当前计划版本已存在有效评量表）
  } finally {
    recreating.value = false;
  }
}

function backToList() {
  const status = queryText('status');
  router.push({
    path: '/focus/plan/review',
    query: status ? { status } : {},
  });
}

function goPlanDetail() {
  if (!detail.value?.planId) return;
  router.push({
    path: '/focus/plan/detail',
    query: { id: String(detail.value.planId) },
  });
}

function goMeeting() {
  if (!detail.value?.planId) return;
  router.push({
    path: '/focus/plan/meeting',
    query: { planId: String(detail.value.planId) },
  });
}
</script>

<template>
  <template v-if="detailId || resolving">
    <BasePage v-if="detail">
      <div class="base-action-bar review-bar">
        <div class="review-bar__left">
          <Button @click="backToList">返回列表</Button>
          <Button v-if="detail.planId" @click="goPlanDetail"> 查看计划 </Button>
          <Button v-if="detail.planId" @click="goMeeting"> 团队会议 </Button>
          <span class="review-bar__title">
            {{ detail.reviewNo }} · {{ detail.childName || '-' }} · 计划
            {{ detail.planNo || detail.planId }} v{{ detail.planVersion ?? 1 }}
          </span>
          <BaseStatusTag
            :text="statusText(detail.status)"
            :tone="REVIEW_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
          />
        </div>
        <div class="review-bar__actions">
          <Button
            v-if="detail.status === '0' && canRate"
            :loading="savingItems"
            @click="saveAll(false)"
          >
            保存评量
          </Button>
          <Button
            v-if="detail.status === '0' && canSubmit"
            :loading="submitting"
            type="primary"
            @click="submitForAudit"
          >
            提交复核
          </Button>
          <Button
            v-if="detail.status === '1' && canAudit"
            :loading="auditing"
            type="primary"
            @click="openAudit(true)"
          >
            复核通过
          </Button>
          <Button
            v-if="detail.status === '1' && canAudit"
            danger
            @click="openAudit(false)"
          >
            退回修改
          </Button>
          <Button
            v-if="(detail.status === '0' || detail.status === '1') && canAudit"
            danger
            type="link"
            @click="openInvalidate"
          >
            作废评量表
          </Button>
          <Button
            v-if="detail.status === '2' && canRevise"
            :loading="revising"
            type="primary"
            @click="openRevise"
          >
            一键带入修订
          </Button>
          <Button
            v-if="detail.status === '3' && canCreate"
            :loading="recreating"
            type="primary"
            @click="recreateReview"
          >
            重新发起评量
          </Button>
        </div>
      </div>

      <Alert
        v-if="statusAlert.message"
        class="mb-3"
        :message="statusAlert.message"
        show-icon
        :type="statusAlert.type"
      />

      <div class="review-card">
        <div class="review-card__head">
          <h3 class="review-card__title">评量基本信息</h3>
          <span class="review-sub">
            已评 {{ ratedCount }} / {{ rows.length }} 项
          </span>
        </div>
        <Descriptions :column="3" bordered size="small">
          <DescriptionsItem label="评量编号">
            {{ detail.reviewNo || detail.id }}
          </DescriptionsItem>
          <DescriptionsItem label="评量日期">
            {{ detail.reviewDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="状态">
            <BaseStatusTag
              :text="statusText(detail.status)"
              :tone="REVIEW_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
            />
          </DescriptionsItem>
          <DescriptionsItem label="计划">
            {{ detail.planNo || detail.planId }} · v{{
              detail.planVersion ?? 1
            }}
          </DescriptionsItem>
          <DescriptionsItem label="儿童">
            {{ detail.childName || '-' }}
            <span v-if="detail.childNo" class="review-sub">
              （{{ detail.childNo }}）
            </span>
          </DescriptionsItem>
          <DescriptionsItem label="评量人">
            {{ detail.reviewerName || '系统自动生成（待分配）' }}
          </DescriptionsItem>
          <DescriptionsItem label="复核人">
            {{ detail.auditorName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="复核时间">
            {{ detail.auditTime || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="总体达成率（参考值）">
            <span class="review-rate">
              {{ rateText(detail.overallRate) }}
            </span>
            <span class="review-sub">（复核通过后计算）</span>
          </DescriptionsItem>
          <DescriptionsItem label="整体说明" :span="3">
            {{ detail.comment || '-' }}
          </DescriptionsItem>
          <DescriptionsItem
            v-if="detail.auditComment"
            label="复核意见"
            :span="3"
          >
            {{ detail.auditComment }}
          </DescriptionsItem>
          <DescriptionsItem
            v-if="detail.remark"
            label="备注 / 作废原因"
            :span="3"
          >
            {{ detail.remark }}
          </DescriptionsItem>
        </Descriptions>
      </div>

      <div class="review-card">
        <div class="review-card__head">
          <h3 class="review-card__title">
            短期目标评量项
            <span class="review-sub">
              {{ rows.length }} 项 · 已评 {{ ratedCount }} 项
            </span>
          </h3>
          <span class="review-sub">
            评量项来自当前计划版本快照，不可增删；达成率 =（达成 + 0.5 ×
            部分达成）÷ 应评项数（不再适用不计入）
          </span>
        </div>

        <Alert
          v-if="rows.length === 0"
          message="当前计划版本无短期目标快照，无法进行阶段评量。"
          show-icon
          type="warning"
        />

        <Form v-else layout="vertical">
          <div class="review-item-list">
            <div
              v-for="(row, index) in rows"
              :key="String(row.item.goalId)"
              class="review-item"
            >
              <div class="review-item__head">
                <div class="review-item__title">
                  <span class="review-item__no">
                    {{ row.item.goalNo || `目标 #${index + 1}` }}
                  </span>
                  <span class="review-item__desc">
                    {{ row.item.goalDesc || '-' }}
                  </span>
                </div>
                <Tag
                  v-if="row.achieveLevel"
                  :color="ACHIEVE_TONE[row.achieveLevel] ?? 'default'"
                >
                  {{ ACHIEVE_LABELS[row.achieveLevel] || row.achieveLevel }}
                </Tag>
                <Tag v-else color="orange">未评</Tag>
              </div>

              <div class="review-snapshot">
                <span
                  v-for="line in snapshotSummary(row)"
                  :key="line"
                  class="review-snapshot__item"
                >
                  {{ line }}
                </span>
              </div>

              <div class="review-item__grid">
                <FormItem
                  class="review-field"
                  label="达成程度（必选，无默认值）"
                  required
                >
                  <RadioGroup
                    v-model:value="row.achieveLevel"
                    button-style="solid"
                    :disabled="!editable"
                    size="small"
                  >
                    <RadioButton
                      v-for="option in ACHIEVE_OPTIONS"
                      :key="option.value"
                      :value="option.value"
                    >
                      {{ option.label }}
                    </RadioButton>
                  </RadioGroup>
                </FormItem>
                <FormItem
                  class="review-field"
                  label="评量依据（必填，最多 500 字）"
                  required
                >
                  <Textarea
                    v-model:value="row.basis"
                    :disabled="!editable"
                    :maxlength="500"
                    placeholder="如：阶段训练后现场观察、家长反馈、训练记录数据等"
                    :rows="2"
                  />
                </FormItem>
                <FormItem
                  class="review-field"
                  label="调整建议（选填，可一键带入修订备注）"
                >
                  <Textarea
                    v-model:value="row.suggestion"
                    :disabled="!editable"
                    :maxlength="500"
                    placeholder="下一阶段训练目标/方式/频次的调整建议"
                    :rows="2"
                  />
                </FormItem>
              </div>
            </div>
          </div>

          <FormItem
            v-if="detail.status === '0'"
            class="mt-3"
            label="评量整体说明（可选，提交复核时一并提交）"
          >
            <Textarea
              v-model:value="submitComment"
              :disabled="!canSubmit && !canRate"
              :maxlength="1000"
              placeholder="对本次阶段评量的整体说明，如整体进展、需重点支持事项等"
              :rows="3"
            />
          </FormItem>
        </Form>
      </div>
    </BasePage>

    <BasePage v-else>
      <div v-if="detailMissing" class="review-missing">
        <Alert message="阶段评量表不存在或无权访问" show-icon type="error" />
        <Button class="mt-3" @click="backToList">返回列表</Button>
      </div>
      <div v-else class="review-loading">
        <Spin size="large" tip="正在加载阶段评量表..." />
      </div>
    </BasePage>
  </template>

  <BaseSearchTablePage
    v-else
    :key="refreshKey"
    :form-options="listFormOptions"
    :grid-options="listGridOptions"
  >
    <template #reviewNo="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        {{ row.reviewNo || row.id }}
      </Button>
    </template>
    <template #planVersion="{ row }">v{{ row.planVersion ?? 1 }}</template>
    <template #progress="{ row }">
      {{ row.ratedCount ?? 0 }} / {{ row.itemCount ?? 0 }}
    </template>
    <template #overallRate="{ row }">
      {{ rateText(row.overallRate) }}
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="REVIEW_STATUS_TONE[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        查看 / 办理
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 复核 / 退回 -->
  <Modal
    v-model:open="auditOpen"
    :confirm-loading="auditing"
    :ok-text="auditPass ? '确认通过' : '确认退回'"
    :title="auditPass ? '复核通过阶段评量' : '退回修改阶段评量'"
    width="560px"
    @ok="submitAudit"
  >
    <Alert
      v-if="auditPass"
      class="mb-3"
      message="通过后系统将计算总体达成率（参考值）、联动短期目标状态，此后评量表不可再修改；可一键带入修订生成新版计划。"
      show-icon
      type="info"
    />
    <Alert
      v-else
      class="mb-3"
      message="退回后评量表回到「待评」状态，评量人可修改后重新提交。"
      show-icon
      type="warning"
    />
    <Form layout="vertical">
      <FormItem
        :label="
          auditPass
            ? '复核意见（可选，最多 500 字）'
            : '退回原因（必填，最多 500 字）'
        "
        :required="!auditPass"
      >
        <Textarea
          v-model:value="auditComment"
          :maxlength="500"
          :placeholder="
            auditPass
              ? '可填写对评量结果与后续训练的复核意见'
              : '请说明需要补充或修改的评量项与原因'
          "
          :rows="3"
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 作废 -->
  <Modal
    v-model:open="invalidateOpen"
    :confirm-loading="invalidating"
    ok-text="确认作废"
    title="作废阶段评量表"
    width="520px"
    @ok="submitInvalidate"
  >
    <Alert
      class="mb-3"
      message="作废后该评量表不再参与达成率计算且不可恢复；如仍需评量，可在同一计划版本重新发起。"
      show-icon
      type="warning"
    />
    <Form layout="vertical">
      <FormItem label="作废原因（可选，最多 500 字）">
        <Textarea
          v-model:value="invalidateReason"
          :maxlength="500"
          placeholder="如：评量对象变更、重复发起等"
          :rows="3"
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 一键带入修订 -->
  <Modal
    v-model:open="reviseOpen"
    :confirm-loading="revising"
    ok-text="生成新版计划草稿"
    title="按阶段评量建议一键带入修订"
    width="560px"
    @ok="submitRevise"
  >
    <Alert
      class="mb-3"
      message="将调用计划修订：保留当前旧版本（不再作为当前版本），生成 v+1 新版草稿，并把各评量项的调整建议写入对应目标备注。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <FormItem label="修订原因（可选，留空自动生成）">
        <Input
          v-model:value="reviseReason"
          :maxlength="200"
          placeholder="留空自动写入：阶段评量 <评量编号> 调整建议带入修订"
        />
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.review-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}

.review-bar__left {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.review-bar__title {
  margin-left: 4px;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.review-bar__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.review-card {
  padding: var(--base-space-4);
  margin-top: var(--base-space-3);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.review-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--base-space-3);
}

.review-card__title {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: baseline;
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.review-sub {
  font-size: 12px;
  font-weight: 400;
  color: var(--base-muted);
}

.review-rate {
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.review-item-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.review-item {
  padding: 12px;
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.review-item__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.review-item__title {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: 8px;
  align-items: baseline;
  min-width: 0;
}

.review-item__no {
  font-weight: 600;
  color: var(--base-ink);
}

.review-item__desc {
  color: var(--base-ink);
}

.review-snapshot {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  padding: 8px 10px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--base-muted);
  background: hsl(var(--muted) / 50%);
  border-radius: var(--base-radius-sm);
}

.review-item__grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 8px;
  margin-top: 10px;
}

.review-field {
  margin-bottom: 0;
}

.review-loading,
.review-missing {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 320px;
}

@media (width >= 1200px) {
  .review-item__grid {
    grid-template-columns: minmax(280px, 1fr) minmax(0, 1.2fr) minmax(0, 1.2fr);
  }
}
</style>
