<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusPlanBoard,
  FocusPlanCompare,
  FocusPlanDetail,
  FocusPlanGoal,
  FocusPlanReviewForm,
  FocusPlanSignForm,
  FocusPlanVersion,
} from '#/api/focus/plan';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref, watch } from 'vue';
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
  message,
  Modal,
  Select,
  Spin,
  TabPane,
  Tabs,
  Textarea,
} from 'ant-design-vue';

import {
  closeFocusPlanApi,
  compareFocusPlanApi,
  getFocusPlanBoardApi,
  getFocusPlanDetailApi,
  getFocusPlanVersionsApi,
  reviewFocusPlanApi,
  reviseFocusPlanApi,
  signFocusPlanApi,
  submitFocusPlanApi,
} from '#/api/focus/plan';
import { dictLabel, getDictsApi } from '#/api/system/dict';

defineOptions({ name: 'FocusPlanDetail' });

const PLAN_TYPE_LABELS: Record<string, string> = {
  '1': 'IEP',
  '2': 'IRP',
  '3': '送教上门教育康复方案',
};
const PLAN_STATUS_LABELS: Record<string, string> = {
  '0': '草稿',
  '1': '待审议',
  '2': '待签字',
  '3': '已生效',
  '4': '执行中',
  '5': '待复评',
  '6': '已结案',
  '7': '已修订',
};
const PLAN_STATUS_TONE: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'orange',
  '3': 'green',
  '4': 'teal',
  '5': 'purple',
  '6': 'rose',
  '7': 'red',
};
const PLAN_TYPE_TONE: Record<string, BaseTone> = {
  '1': 'blue',
  '2': 'teal',
  '3': 'purple',
};
const GOAL_TYPE_LABELS: Record<string, string> = { '1': '长期', '2': '短期' };
const GOAL_TYPE_TONE: Record<string, BaseTone> = { '1': 'purple', '2': 'teal' };
const GOAL_STATUS_LABELS: Record<string, string> = {
  '1': '未开始',
  '2': '进行中',
  '3': '已达成',
  '4': '未达成',
  '5': '已调整',
  '6': '已取消',
};
const GOAL_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'amber',
  '2': 'blue',
  '3': 'green',
  '4': 'red',
  '5': 'purple',
  '6': 'rose',
};
const MEASURE_LABELS: Record<string, string> = {
  '1': '观察量表',
  '2': '次数记录',
  '3': '测试',
  '4': '其他',
};
const SERVICE_TYPE_LABELS: Record<string, string> = {
  '1': '教育训练',
  '2': '康复训练',
  '3': '康复医疗',
  '4': '辅助器具',
  '5': '心理支持',
  '6': '家庭支持',
  '7': '其他',
};
const CHANGE_LABELS: Record<string, string> = {
  added: '新增',
  changed: '变更',
  removed: '删除',
};
const CHANGE_TONE: Record<string, BaseTone> = {
  added: 'green',
  changed: 'orange',
  removed: 'red',
};

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canEdit = computed(() => hasPerm('focus:plan:edit'));
const canSubmit = computed(() => hasPerm('focus:plan:submit'));
const canReview = computed(() => hasPerm('focus:plan:review'));
const canSign = computed(() => hasPerm('focus:plan:sign'));
const canRevise = computed(() => hasPerm('focus:plan:revise'));
const canClose = computed(() => hasPerm('focus:plan:close'));
const canMeetingList = computed(() => hasPerm('focus:meeting:list'));
const canMeetingAdd = computed(() => hasPerm('focus:meeting:add'));
const canReviewList = computed(() => hasPerm('focus:stageReview:list'));
const canReviewCreate = computed(() => hasPerm('focus:stageReview:create'));
const MEETING_STATUS_TEXT: Record<string, string> = {
  '1': '待归档',
  '2': '已归档',
};
const REVIEW_STATUS_TEXT: Record<string, string> = {
  '0': '待评',
  '1': '待复核',
  '2': '已确认',
  '3': '已作废',
};

const planId = computed(() => String(route.query.id ?? ''));
const loading = ref(false);
const detail = ref<FocusPlanDetail>();
const activeTab = ref('content');

const planTypeDict = ref<DictDataItem[]>([]);
const planStatusDict = ref<DictDataItem[]>([]);

function planTypeText(value?: string) {
  return (
    dictLabel(planTypeDict.value, value) ||
    PLAN_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function planStatusText(value?: string) {
  return (
    dictLabel(planStatusDict.value, value) ||
    PLAN_STATUS_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function goalTypeText(value?: string) {
  return GOAL_TYPE_LABELS[value ?? ''] || value || '-';
}
function goalStatusText(value?: string) {
  return GOAL_STATUS_LABELS[value ?? ''] || value || '未开始';
}
function measureText(value?: string) {
  return MEASURE_LABELS[value ?? ''] || value || '-';
}
function serviceTypeText(value?: string) {
  return SERVICE_TYPE_LABELS[value ?? ''] || value || '-';
}

const isDraft = computed(() => detail.value?.status === '0');
const isPendingReview = computed(() => detail.value?.status === '1');
const isPendingSign = computed(() => detail.value?.status === '2');
const isClosed = computed(() => detail.value?.status === '6');
const isRevised = computed(() => detail.value?.status === '7');
const isActive = computed(() =>
  ['3', '4', '5'].includes(detail.value?.status ?? ''),
);
const isCurrent = computed(() => detail.value?.isCurrent === '1');
const canEditDraft = computed(
  () => isDraft.value && isCurrent.value && canEdit.value,
);
const canCancelClose = computed(() =>
  ['4', '5'].includes(detail.value?.status ?? ''),
);

const longGoals = computed(
  () => detail.value?.goals?.filter((g) => g.goalType === '1') ?? [],
);
const shortGoals = computed(
  () => detail.value?.goals?.filter((g) => g.goalType === '2') ?? [],
);
const dimScoreEntries = computed(() =>
  Object.entries(detail.value?.sourceDimScores ?? {}),
);

interface SignParty {
  attachmentId?: number | string;
  name?: string;
  relation?: string;
  time?: string;
}

const hasSignRecord = computed(
  () => Object.keys(detail.value?.signRecord ?? {}).length > 0,
);
const guardianSign = computed<SignParty>(
  () => (detail.value?.signRecord?.guardianSign ?? {}) as SignParty,
);
const orgSign = computed<SignParty>(
  () => (detail.value?.signRecord?.orgSign ?? {}) as SignParty,
);

/* ===== 数据加载 ===== */
const board = ref<FocusPlanBoard>();
const boardLoading = ref(false);
const versions = ref<FocusPlanVersion[]>([]);
const versionsLoading = ref(false);

async function loadBoard() {
  if (!planId.value) return;
  boardLoading.value = true;
  try {
    board.value = await getFocusPlanBoardApi(planId.value);
  } catch {
    board.value = undefined;
  } finally {
    boardLoading.value = false;
  }
}

async function loadVersions() {
  if (!planId.value) return;
  versionsLoading.value = true;
  try {
    versions.value = await getFocusPlanVersionsApi(planId.value);
    initCompareSelection();
  } catch {
    versions.value = detail.value?.versions ?? [];
  } finally {
    versionsLoading.value = false;
  }
}

async function loadDetail() {
  if (!planId.value) {
    message.warning('缺少计划 ID');
    return;
  }
  loading.value = true;
  compareResult.value = undefined;
  try {
    detail.value = await getFocusPlanDetailApi(planId.value);
    versions.value = detail.value.versions ?? [];
    initCompareSelection();
    await Promise.all([loadBoard(), loadVersions()]);
  } catch {
    detail.value = undefined;
    board.value = undefined;
    versions.value = [];
  } finally {
    loading.value = false;
  }
}

function backToList() {
  router.push({ path: '/focus/plan/index' });
}

function goEdit() {
  router.push({ path: '/focus/plan/edit', query: { id: planId.value } });
}

function goVersion(id: number | string) {
  if (String(id) === planId.value) return;
  router.push({ path: '/focus/plan/detail', query: { id: String(id) } });
}

function goMeetings() {
  router.push({
    path: '/focus/plan/meeting',
    query: { planId: planId.value },
  });
}

function goMeetingCreate() {
  router.push({
    path: '/focus/plan/meeting',
    query: { action: 'create', planId: planId.value },
  });
}

function goReviews() {
  router.push({ path: '/focus/plan/review', query: { planId: planId.value } });
}

function goReviewDetail(id: number | string) {
  router.push({
    path: '/focus/plan/review',
    query: { id: String(id), planId: planId.value },
  });
}

/* ===== 提交审议 ===== */
const submitting = ref(false);
function confirmSubmit() {
  Modal.confirm({
    content:
      '提交后进入「待审议」，草稿不可直接编辑。系统将校验至少 1 条长期目标、1 条短期目标及短期目标 6 项量化字段。',
    okText: '确认提交',
    title: '提交审议',
    onOk: async () => {
      submitting.value = true;
      try {
        await submitFocusPlanApi(planId.value);
        message.success('已提交审议');
        await loadDetail();
      } finally {
        submitting.value = false;
      }
    },
  });
}

/* ===== 审核 ===== */
const reviewOpen = ref(false);
const reviewPass = ref(true);
const reviewComment = ref('');
const reviewSaving = ref(false);
const reviewTitle = computed(() =>
  reviewPass.value ? '审核通过' : '退回修改',
);

function openReview(pass: boolean) {
  reviewPass.value = pass;
  reviewComment.value = '';
  reviewOpen.value = true;
}

async function submitReview() {
  if (!reviewPass.value && !reviewComment.value.trim()) {
    message.warning('退回修改必须填写退回原因');
    return;
  }
  reviewSaving.value = true;
  try {
    const payload: FocusPlanReviewForm = {
      pass: reviewPass.value,
      comment: reviewComment.value.trim() || undefined,
    };
    await reviewFocusPlanApi(planId.value, payload);
    message.success(
      reviewPass.value ? '审核通过，等待监护人及机构签字' : '已退回修改',
    );
    reviewOpen.value = false;
    await loadDetail();
  } finally {
    reviewSaving.value = false;
  }
}

/* ===== 签字 ===== */
const signOpen = ref(false);
const signSaving = ref(false);
const signForm = reactive({
  guardianName: '',
  guardianRelation: '',
  guardianTime: '',
  guardianAttachmentId: '',
  orgName: '',
  orgTime: '',
});

function pad(value: number) {
  return String(value).padStart(2, '0');
}
function localNow() {
  const now = new Date();
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(
    now.getHours(),
  )}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

function openSign() {
  const now = localNow();
  signForm.guardianName = '';
  signForm.guardianRelation = '';
  signForm.guardianTime = now;
  signForm.guardianAttachmentId = '';
  signForm.orgName = '';
  signForm.orgTime = now;
  signOpen.value = true;
}

async function submitSign() {
  if (
    !signForm.guardianName.trim() ||
    !signForm.guardianRelation.trim() ||
    !signForm.guardianTime.trim() ||
    !signForm.guardianAttachmentId.trim() ||
    !signForm.orgName.trim() ||
    !signForm.orgTime.trim()
  ) {
    message.warning(
      '须同时填写监护人签字（姓名、关系、时间、签字附件）与机构签发（姓名、时间）',
    );
    return;
  }
  signSaving.value = true;
  try {
    const payload: FocusPlanSignForm = {
      guardianSign: {
        name: signForm.guardianName.trim(),
        relation: signForm.guardianRelation.trim(),
        time: signForm.guardianTime.trim(),
        attachmentId: signForm.guardianAttachmentId.trim(),
      },
      orgSign: {
        name: signForm.orgName.trim(),
        time: signForm.orgTime.trim(),
      },
    };
    const result = await signFocusPlanApi(planId.value, payload);
    message.success(
      `双签完成，计划已生效${result?.effectiveAt ? `（${result.effectiveAt}）` : ''}`,
    );
    signOpen.value = false;
    await loadDetail();
  } finally {
    signSaving.value = false;
  }
}

/* ===== 修订 ===== */
const reviseOpen = ref(false);
const reviseReason = ref('');
const reviseSaving = ref(false);

function openRevise() {
  reviseReason.value = '';
  reviseOpen.value = true;
}

async function submitRevise() {
  if (!reviseReason.value.trim()) {
    message.warning('请填写修订原因');
    return;
  }
  reviseSaving.value = true;
  try {
    const newId = await reviseFocusPlanApi(planId.value, {
      reason: reviseReason.value.trim(),
    });
    message.success('已生成新版本草稿，请继续调整目标与服务');
    reviseOpen.value = false;
    await (newId
      ? router.push({
          path: '/focus/plan/edit',
          query: { id: String(newId) },
        })
      : loadDetail());
  } finally {
    reviseSaving.value = false;
  }
}

/* ===== 结案 ===== */
const closeOpen = ref(false);
const closeSummary = ref('');
const closeSaving = ref(false);

function openClose() {
  closeSummary.value = '';
  closeOpen.value = true;
}

async function submitClose() {
  if (!closeSummary.value.trim()) {
    message.warning('请填写结案总结');
    return;
  }
  closeSaving.value = true;
  try {
    await closeFocusPlanApi(planId.value, {
      closeSummary: closeSummary.value.trim(),
    });
    message.success('计划已结案');
    closeOpen.value = false;
    await loadDetail();
  } finally {
    closeSaving.value = false;
  }
}

/* ===== 版本链与对比 ===== */
const versionsSorted = computed(() =>
  versions.value.toSorted((a, b) => (a.versionNo ?? 0) - (b.versionNo ?? 0)),
);
const versionSelectOptions = computed(() =>
  versionsSorted.value.map((v) => ({
    label: `v${v.versionNo ?? 1} · ${v.planNo ?? v.id} · ${planStatusText(v.status)}`,
    value: String(v.id),
  })),
);
const compareOldId = ref<string>();
const compareNewId = ref<string>();
const compareResult = ref<FocusPlanCompare>();
const comparing = ref(false);

function initCompareSelection() {
  const list = versionsSorted.value;
  const first = list[0];
  if (!first) {
    compareOldId.value = undefined;
    compareNewId.value = undefined;
    return;
  }
  const current =
    list.find((v) => String(v.id) === planId.value) ?? list.at(-1);
  if (!current) {
    compareOldId.value = undefined;
    compareNewId.value = undefined;
    return;
  }
  const currentIndex = list.findIndex(
    (v) => String(v.id) === String(current.id),
  );
  const prev = currentIndex > 0 ? list[currentIndex - 1] : undefined;
  if (prev) {
    compareOldId.value = String(prev.id);
    compareNewId.value = String(current.id);
  } else if (list.length > 1) {
    const second = list[1];
    compareOldId.value = String(first.id);
    compareNewId.value = second ? String(second.id) : undefined;
  } else {
    compareOldId.value = String(first.id);
    compareNewId.value = undefined;
  }
}

async function runCompare(oldId?: string, newId?: string) {
  const oldValue = oldId ?? compareOldId.value;
  const newValue = newId ?? compareNewId.value;
  if (!oldValue || !newValue) {
    message.warning('请选择两个版本进行对比');
    return;
  }
  if (oldValue === newValue) {
    message.warning('请选择两个不同版本进行对比');
    return;
  }
  comparing.value = true;
  try {
    compareResult.value = await compareFocusPlanApi({
      oldId: oldValue,
      newId: newValue,
    });
  } finally {
    comparing.value = false;
  }
}

function comparePrevVersion(version: FocusPlanVersion) {
  const list = versionsSorted.value;
  const index = list.findIndex((v) => String(v.id) === String(version.id));
  if (index <= 0) {
    message.info('当前已是首个版本，没有更早版本可供对比');
    return;
  }
  const prev = list[index - 1];
  if (!prev) return;
  compareOldId.value = String(prev.id);
  compareNewId.value = String(version.id);
  void runCompare(compareOldId.value, compareNewId.value);
}

function swapCompare() {
  const temp = compareOldId.value;
  compareOldId.value = compareNewId.value;
  compareNewId.value = temp;
  compareResult.value = undefined;
}

const compareSummaryTags = computed(() => {
  const c = compareResult.value;
  if (!c) return [];
  return [
    {
      label: `基础字段变更 ${c.basicChangedCount ?? 0}`,
      tone: 'blue' as BaseTone,
    },
    {
      label: `目标：新增 ${c.goalAddedCount ?? 0} / 删除 ${c.goalRemovedCount ?? 0} / 变更 ${c.goalChangedCount ?? 0}`,
      tone: 'purple' as BaseTone,
    },
    {
      label: `服务：新增 ${c.serviceAddedCount ?? 0} / 删除 ${c.serviceRemovedCount ?? 0} / 变更 ${c.serviceChangedCount ?? 0}`,
      tone: 'teal' as BaseTone,
    },
  ];
});

function changeLabel(type?: string) {
  return CHANGE_LABELS[type ?? ''] ?? type ?? '-';
}
function changeTone(type?: string): BaseTone {
  return CHANGE_TONE[type ?? ''] ?? 'blue';
}

/* ===== 看板状态统计 ===== */
const boardStatusEntries = computed(() =>
  Object.entries(board.value?.goalStatusCounts ?? {}).filter(
    ([, count]) => Number(count) > 0,
  ),
);
function completionRateText(value?: null | number | string) {
  if (value === null || value === undefined || value === '') return '-';
  return `${value}%`;
}
function meetingStatusText(value?: string) {
  return MEETING_STATUS_TEXT[value ?? ''] || value || '-';
}
function reviewStatusText(value?: string) {
  return REVIEW_STATUS_TEXT[value ?? ''] || value || '-';
}
function overdueDaysText(goal: FocusPlanGoal) {
  return goal.overdue ? `已超期 ${goal.overdueDays ?? 0} 天` : '正常';
}

function onTabChange(key: number | string) {
  if (key === 'board') {
    void loadBoard();
  } else if (key === 'versions') {
    void loadVersions();
  }
}

watch(
  planId,
  () => {
    activeTab.value = 'content';
    void loadDetail();
  },
  { immediate: true },
);

onMounted(async () => {
  const [typeDict, statusDict] = await Promise.all([
    getDictsApi('focus_plan_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_plan_status').catch((): DictDataItem[] => []),
  ]);
  planTypeDict.value = typeDict;
  planStatusDict.value = statusDict;
});
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="backToList">返回列表</Button>
      <span class="ml-2 text-base font-medium">
        {{
          detail
            ? `${detail.planNo} · ${detail.childName ?? ''} · v${detail.versionNo ?? 1}`
            : '计划详情'
        }}
      </span>
      <BaseStatusTag
        v-if="detail"
        class="ml-2"
        :text="planStatusText(detail.status)"
        :tone="PLAN_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
      />
      <BaseStatusTag
        v-if="detail && detail.isCurrent !== '1'"
        class="ml-1"
        text="历史版本"
        tone="red"
      />
      <Button class="ml-2" :loading="loading" @click="loadDetail">刷新</Button>
      <template v-if="detail">
        <Button v-if="canEditDraft" class="ml-2" type="primary" @click="goEdit">
          编辑草稿
        </Button>
        <Button
          v-if="isDraft && canSubmit"
          class="ml-2"
          :loading="submitting"
          type="primary"
          @click="confirmSubmit"
        >
          提交审议
        </Button>
        <template v-if="isPendingReview && canReview">
          <Button class="ml-2" type="primary" @click="openReview(true)">
            审核通过
          </Button>
          <Button class="ml-2" danger @click="openReview(false)">
            退回修改
          </Button>
        </template>
        <Button
          v-if="isPendingSign && canSign"
          class="ml-2"
          type="primary"
          @click="openSign"
        >
          签字生效
        </Button>
        <Button
          v-if="isActive && isCurrent && canRevise"
          class="ml-2"
          @click="openRevise"
        >
          发起修订
        </Button>
        <Button
          v-if="canCancelClose && canClose"
          class="ml-2"
          danger
          @click="openClose"
        >
          结案
        </Button>
      </template>
    </div>

    <Spin :spinning="loading">
      <div v-if="detail" class="plan-detail">
        <Alert
          v-if="isDraft && detail.rejectReason"
          :message="`审核退回原因：${detail.rejectReason}`"
          show-icon
          type="warning"
        />
        <Alert
          v-if="detail.reviseReason"
          :message="`修订原因：${detail.reviseReason}`"
          show-icon
          type="info"
        />
        <Alert
          v-if="isRevised"
          message="该版本已被修订替代，仅供追溯查看；请查看当前版本办理后续业务。"
          show-icon
          type="warning"
        />
        <Alert
          v-if="isClosed"
          :message="`计划已结案${detail.closeTime ? `（${detail.closeTime}）` : ''}：${detail.closeSummary || '-'}`"
          show-icon
          type="info"
        />
        <Alert
          v-if="isDraft && !canEditDraft"
          message="当前账号仅可查看该草稿，编辑需草稿编辑权限。"
          show-icon
          type="info"
        />

        <Tabs v-model:active-key="activeTab" @change="onTabChange">
          <TabPane key="content" tab="计划内容">
            <div class="plan-tab-body">
              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">基本信息</h3>
                  <BaseStatusTag
                    :text="planTypeText(detail.planType)"
                    :tone="PLAN_TYPE_TONE[detail.planType ?? ''] ?? 'blue'"
                  />
                </div>
                <Descriptions :column="3" bordered size="small">
                  <DescriptionsItem label="计划编号">
                    {{ detail.planNo ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="计划类型">
                    {{ planTypeText(detail.planType) }}
                  </DescriptionsItem>
                  <DescriptionsItem label="版本">
                    v{{ detail.versionNo ?? 1 }}
                    <BaseStatusTag
                      v-if="detail.isCurrent === '1'"
                      class="ml-1"
                      text="当前版本"
                      tone="green"
                    />
                    <BaseStatusTag
                      v-else
                      class="ml-1"
                      text="历史版本"
                      tone="red"
                    />
                  </DescriptionsItem>
                  <DescriptionsItem label="儿童姓名">
                    {{ detail.childName ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="儿童编号">
                    {{ detail.childNo ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="状态">
                    <BaseStatusTag
                      :text="planStatusText(detail.status)"
                      :tone="PLAN_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
                    />
                  </DescriptionsItem>
                  <DescriptionsItem label="计划周期">
                    {{ detail.cycleStart ?? '-' }} ~
                    {{ detail.cycleEnd ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="下次评量日期">
                    {{ detail.nextReviewDate ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="评估依据">
                    {{
                      detail.sourceAssessmentNo ??
                      detail.sourceAssessmentId ??
                      '-'
                    }}
                  </DescriptionsItem>
                  <DescriptionsItem label="生效时间">
                    {{ detail.effectiveAt ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="创建时间">
                    {{ detail.createTime ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem label="结案时间">
                    {{ detail.closeTime ?? '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem :span="3" label="现状与需求摘要">
                    {{ detail.summary || '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem :span="3" label="结案总结">
                    {{ detail.closeSummary || '-' }}
                  </DescriptionsItem>
                  <DescriptionsItem :span="3" label="备注">
                    {{ detail.remark || '-' }}
                  </DescriptionsItem>
                </Descriptions>
              </div>

              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">来源评估摘要</h3>
                  <span class="plan-sub">
                    仅已完成复核的评估可引用（R03）
                  </span>
                </div>
                <div class="source-assess">
                  <div class="source-assess__grid">
                    <div>
                      <span class="source-assess__label">评估编号</span>
                      <span>{{ detail.sourceAssessmentNo ?? '-' }}</span>
                    </div>
                    <div>
                      <span class="source-assess__label">评估日期</span>
                      <span>{{ detail.sourceAssessmentDate ?? '-' }}</span>
                    </div>
                    <div>
                      <span class="source-assess__label">评估类型</span>
                      <span>
                        {{
                          detail.sourceAssessmentType === '1'
                            ? '基线评估'
                            : detail.sourceAssessmentType === '2'
                              ? '阶段评估'
                              : detail.sourceAssessmentType === '3'
                                ? '复评'
                                : detail.sourceAssessmentType || '-'
                        }}
                      </span>
                    </div>
                    <div>
                      <span class="source-assess__label">总分</span>
                      <span>{{
                        detail.sourceAssessmentTotalScore ?? '-'
                      }}</span>
                    </div>
                  </div>
                  <div
                    v-if="dimScoreEntries.length > 0"
                    class="source-assess__dims"
                  >
                    <span class="source-assess__label">维度得分</span>
                    <div class="source-assess__chips">
                      <span
                        v-for="[code, score] in dimScoreEntries"
                        :key="code"
                        class="source-assess__chip"
                      >
                        {{ code }}：{{ score }}
                      </span>
                    </div>
                  </div>
                  <div class="source-assess__row">
                    <span class="source-assess__label">优势</span>
                    <span>{{ detail.sourceStrengths || '-' }}</span>
                  </div>
                  <div class="source-assess__row">
                    <span class="source-assess__label">关注点</span>
                    <span>{{ detail.sourceConcerns || '-' }}</span>
                  </div>
                </div>
              </div>

              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">
                    目标
                    <span class="plan-sub">
                      长期 {{ longGoals.length }} / 短期 {{ shortGoals.length }}
                    </span>
                  </h3>
                </div>
                <div
                  v-if="(detail.goals?.length ?? 0) === 0"
                  class="plan-empty"
                >
                  尚未配置目标
                </div>
                <template v-else>
                  <div class="plan-group-title">
                    长期目标（{{ longGoals.length }}）
                  </div>
                  <div v-if="longGoals.length === 0" class="plan-empty">
                    暂无长期目标
                  </div>
                  <div
                    v-for="goal in longGoals"
                    :key="String(goal.id)"
                    class="goal-card"
                  >
                    <div class="goal-card__head">
                      <div class="goal-card__title">
                        <span class="goal-card__no">{{ goal.goalNo }}</span>
                        <BaseStatusTag
                          :text="goalTypeText(goal.goalType)"
                          :tone="
                            GOAL_TYPE_TONE[goal.goalType ?? '1'] ?? 'purple'
                          "
                        />
                        <BaseStatusTag
                          :text="goalStatusText(goal.status)"
                          :tone="
                            GOAL_STATUS_TONE[goal.status ?? '1'] ?? 'amber'
                          "
                        />
                        <BaseStatusTag
                          v-if="goal.overdue"
                          :text="`超期 ${goal.overdueDays ?? 0} 天`"
                          tone="red"
                        />
                      </div>
                    </div>
                    <p class="goal-card__desc">{{ goal.goalDesc }}</p>
                    <div class="goal-card__meta">
                      <span v-if="goal.dimensionCode">
                        维度：{{ goal.dimensionCode }}
                      </span>
                      <span v-if="goal.ownerName">
                        责任人：{{ goal.ownerName }}
                      </span>
                      <span v-if="goal.startDate || goal.endDate">
                        {{ goal.startDate || '-' }} ~ {{ goal.endDate || '-' }}
                      </span>
                      <span v-if="goal.remark">备注：{{ goal.remark }}</span>
                    </div>
                  </div>

                  <div class="plan-group-title">
                    短期目标（{{ shortGoals.length }}）
                  </div>
                  <div v-if="shortGoals.length === 0" class="plan-empty">
                    暂无短期目标
                  </div>
                  <div
                    v-for="goal in shortGoals"
                    :key="String(goal.id)"
                    class="goal-card"
                  >
                    <div class="goal-card__head">
                      <div class="goal-card__title">
                        <span class="goal-card__no">{{ goal.goalNo }}</span>
                        <BaseStatusTag
                          :text="goalTypeText(goal.goalType)"
                          :tone="GOAL_TYPE_TONE[goal.goalType ?? '2'] ?? 'teal'"
                        />
                        <BaseStatusTag
                          :text="goalStatusText(goal.status)"
                          :tone="
                            GOAL_STATUS_TONE[goal.status ?? '1'] ?? 'amber'
                          "
                        />
                        <BaseStatusTag
                          v-if="goal.overdue"
                          :text="`超期 ${goal.overdueDays ?? 0} 天`"
                          tone="red"
                        />
                      </div>
                    </div>
                    <p class="goal-card__desc">{{ goal.goalDesc }}</p>
                    <div class="goal-card__fields">
                      <div>
                        <span class="goal-card__label">基线值</span>
                        <span>{{ goal.baselineValue || '未填写' }}</span>
                      </div>
                      <div>
                        <span class="goal-card__label">目标值</span>
                        <span>{{ goal.targetValue || '未填写' }}</span>
                      </div>
                      <div>
                        <span class="goal-card__label">测量方式</span>
                        <span>{{ measureText(goal.measureMethod) }}</span>
                      </div>
                      <div>
                        <span class="goal-card__label">评量频次</span>
                        <span>{{ goal.measureFreq || '未填写' }}</span>
                      </div>
                      <div>
                        <span class="goal-card__label">责任人</span>
                        <span>{{ goal.ownerName || '未填写' }}</span>
                      </div>
                      <div>
                        <span class="goal-card__label">起止日期</span>
                        <span>
                          {{ goal.startDate || '-' }} ~
                          {{ goal.endDate || '-' }}
                        </span>
                      </div>
                    </div>
                    <div v-if="goal.remark" class="goal-card__meta">
                      备注：{{ goal.remark }}
                    </div>
                  </div>
                </template>
              </div>

              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">
                    支持服务
                    <span class="plan-sub">
                      {{ detail.services?.length ?? 0 }} 项
                    </span>
                  </h3>
                </div>
                <div
                  v-if="(detail.services?.length ?? 0) === 0"
                  class="plan-empty"
                >
                  尚未配置支持服务
                </div>
                <div v-else class="service-list">
                  <div
                    v-for="svc in detail.services"
                    :key="String(svc.id)"
                    class="service-card"
                  >
                    <div class="service-card__title">
                      <BaseStatusTag
                        :text="serviceTypeText(svc.serviceType)"
                        tone="blue"
                      />
                      <strong>{{ svc.serviceName }}</strong>
                    </div>
                    <div class="service-card__meta">
                      <span v-if="svc.freqDesc">频次：{{ svc.freqDesc }}</span>
                      <span v-if="svc.durationMin">
                        时长：{{ svc.durationMin }} 分钟
                      </span>
                      <span v-if="svc.provider">
                        提供方：{{ svc.provider }}
                      </span>
                      <span v-if="svc.place">场所：{{ svc.place }}</span>
                      <span v-if="svc.startDate || svc.endDate">
                        {{ svc.startDate || '-' }} ~ {{ svc.endDate || '-' }}
                      </span>
                      <span v-if="svc.remark">备注：{{ svc.remark }}</span>
                    </div>
                  </div>
                </div>
              </div>

              <div v-if="hasSignRecord" class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">签字记录</h3>
                  <span class="plan-sub">
                    双签时间：{{ detail.effectiveAt ?? '-' }}
                  </span>
                </div>
                <div class="sign-grid">
                  <div class="sign-card">
                    <div class="sign-card__title">监护人签字</div>
                    <div class="sign-card__row">
                      姓名：{{ guardianSign.name || '-' }}
                    </div>
                    <div class="sign-card__row">
                      关系：{{ guardianSign.relation || '-' }}
                    </div>
                    <div class="sign-card__row">
                      时间：{{ guardianSign.time || '-' }}
                    </div>
                    <div class="sign-card__row">
                      签字附件 ID：{{ guardianSign.attachmentId ?? '-' }}
                    </div>
                  </div>
                  <div class="sign-card">
                    <div class="sign-card__title">机构签发</div>
                    <div class="sign-card__row">
                      姓名：{{ orgSign.name || '-' }}
                    </div>
                    <div class="sign-card__row">
                      时间：{{ orgSign.time || '-' }}
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </TabPane>

          <TabPane key="board" tab="执行看板">
            <Spin :spinning="boardLoading">
              <div v-if="board" class="plan-tab-body">
                <div class="board-metrics">
                  <div class="board-metric">
                    <span class="board-metric__label">训练场次</span>
                    <strong class="board-metric__value">
                      {{ board.trainingSessionCount ?? 0 }}
                    </strong>
                    <span class="board-metric__hint">已完成训练</span>
                  </div>
                  <div class="board-metric">
                    <span class="board-metric__label">累计训练时长</span>
                    <strong class="board-metric__value">
                      {{ board.trainingMinutes ?? 0 }} 分钟
                    </strong>
                    <span class="board-metric__hint">按有效训练记录汇总</span>
                  </div>
                  <div class="board-metric">
                    <span class="board-metric__label">本周排课 / 完成</span>
                    <strong class="board-metric__value">
                      {{ board.weeklyPlannedCount ?? 0 }} /
                      {{ board.weeklyCompletedCount ?? 0 }}
                    </strong>
                    <span class="board-metric__hint">
                      完成率
                      {{ completionRateText(board.weeklyPlanCompletionRate) }}
                    </span>
                  </div>
                  <div class="board-metric">
                    <span class="board-metric__label">下次评量日期</span>
                    <strong class="board-metric__value">
                      {{ board.nextReviewDate || '-' }}
                    </strong>
                    <span class="board-metric__hint">
                      周期 {{ board.cycleStart || '-' }} ~
                      {{ board.cycleEnd || '-' }}
                    </span>
                  </div>
                </div>

                <div class="plan-card">
                  <div class="plan-card__head">
                    <h3 class="plan-card__title">目标状态分布</h3>
                    <Button size="small" @click="loadBoard">刷新看板</Button>
                  </div>
                  <div
                    v-if="boardStatusEntries.length === 0"
                    class="plan-empty"
                  >
                    暂无目标统计数据
                  </div>
                  <div v-else class="board-status-list">
                    <div
                      v-for="[status, count] in boardStatusEntries"
                      :key="status"
                      class="board-status-item"
                    >
                      <BaseStatusTag
                        :text="goalStatusText(status)"
                        :tone="GOAL_STATUS_TONE[status] ?? 'blue'"
                      />
                      <span>{{ count }} 个目标</span>
                    </div>
                  </div>
                </div>

                <Alert
                  v-if="(board.overdueTips?.length ?? 0) > 0"
                  message="超期目标提示"
                  show-icon
                  type="warning"
                >
                  <template #description>
                    <ul class="board-tips">
                      <li v-for="tip in board.overdueTips" :key="tip">
                        {{ tip }}
                      </li>
                    </ul>
                  </template>
                </Alert>
                <div v-else class="plan-empty">当前没有超期目标</div>

                <div class="plan-card">
                  <div class="plan-card__head">
                    <h3 class="plan-card__title">目标执行明细</h3>
                  </div>
                  <div class="board-goals">
                    <div
                      v-for="goal in board.goals ?? []"
                      :key="String(goal.id)"
                      class="goal-card"
                    >
                      <div class="goal-card__head">
                        <div class="goal-card__title">
                          <span class="goal-card__no">{{ goal.goalNo }}</span>
                          <BaseStatusTag
                            :text="goalTypeText(goal.goalType)"
                            :tone="
                              GOAL_TYPE_TONE[goal.goalType ?? '1'] ?? 'purple'
                            "
                          />
                          <BaseStatusTag
                            :text="goalStatusText(goal.status)"
                            :tone="
                              GOAL_STATUS_TONE[goal.status ?? '1'] ?? 'amber'
                            "
                          />
                          <BaseStatusTag
                            v-if="goal.overdue"
                            :text="overdueDaysText(goal)"
                            tone="red"
                          />
                        </div>
                        <span class="plan-sub">
                          责任人：{{ goal.ownerName || '-' }}
                        </span>
                      </div>
                      <p class="goal-card__desc">{{ goal.goalDesc }}</p>
                      <div class="goal-card__meta">
                        <span v-if="goal.targetValue">
                          目标值：{{ goal.targetValue }}
                        </span>
                        <span v-if="goal.endDate">
                          截止：{{ goal.endDate }}
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
              <div v-else-if="!boardLoading" class="plan-empty">
                暂无执行看板数据
              </div>
            </Spin>
          </TabPane>

          <TabPane key="versions" tab="版本链与对比">
            <Spin :spinning="versionsLoading">
              <div class="plan-tab-body">
                <div class="plan-card">
                  <div class="plan-card__head">
                    <h3 class="plan-card__title">
                      版本链
                      <span class="plan-sub">{{ versions.length }} 个版本</span>
                    </h3>
                    <Button size="small" @click="loadVersions">
                      刷新版本链
                    </Button>
                  </div>
                  <div v-if="versions.length === 0" class="plan-empty">
                    暂无版本记录
                  </div>
                  <div v-else class="version-list">
                    <div
                      v-for="version in versionsSorted"
                      :key="String(version.id)"
                      class="version-item"
                    >
                      <div class="version-item__main">
                        <div class="version-item__title">
                          <strong>v{{ version.versionNo ?? 1 }}</strong>
                          <span>{{ version.planNo }}</span>
                          <BaseStatusTag
                            :text="planStatusText(version.status)"
                            :tone="
                              PLAN_STATUS_TONE[version.status ?? ''] ?? 'blue'
                            "
                          />
                          <BaseStatusTag
                            v-if="version.isCurrent === '1'"
                            text="当前版本"
                            tone="green"
                          />
                          <BaseStatusTag v-else text="历史" tone="red" />
                        </div>
                        <div class="version-item__meta">
                          <span>
                            周期 {{ version.cycleStart || '-' }} ~
                            {{ version.cycleEnd || '-' }}
                          </span>
                          <span>生效：{{ version.effectiveAt || '-' }}</span>
                          <span>创建时间：{{ version.createTime || '-' }}</span>
                          <span v-if="version.reviseReason">
                            修订原因：{{ version.reviseReason }}
                          </span>
                        </div>
                      </div>
                      <div class="version-item__actions">
                        <Button
                          v-if="String(version.id) !== planId"
                          size="small"
                          type="link"
                          @click="goVersion(version.id)"
                        >
                          查看
                        </Button>
                        <Button
                          size="small"
                          type="link"
                          @click="comparePrevVersion(version)"
                        >
                          与上一版本对比
                        </Button>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="plan-card">
                  <div class="plan-card__head">
                    <h3 class="plan-card__title">版本对比</h3>
                  </div>
                  <div class="compare-picker">
                    <div class="compare-picker__item">
                      <span class="plan-sub">旧版本</span>
                      <Select
                        v-model:value="compareOldId"
                        :options="versionSelectOptions"
                        placeholder="选择旧版本"
                        @change="compareResult = undefined"
                      />
                    </div>
                    <Button class="compare-picker__swap" @click="swapCompare">
                      互换
                    </Button>
                    <div class="compare-picker__item">
                      <span class="plan-sub">新版本</span>
                      <Select
                        v-model:value="compareNewId"
                        :options="versionSelectOptions"
                        placeholder="选择新版本"
                        @change="compareResult = undefined"
                      />
                    </div>
                    <Button
                      :disabled="versions.length < 2"
                      :loading="comparing"
                      type="primary"
                      @click="runCompare()"
                    >
                      对比版本
                    </Button>
                  </div>
                  <div v-if="versions.length < 2" class="plan-empty">
                    当前计划仅有 1 个版本，完成一次修订后可进行版本对比
                  </div>

                  <div v-if="compareResult" class="compare-result">
                    <div class="compare-result__head">
                      <strong>
                        v{{ compareResult.oldVersionNo ?? 1 }}
                        {{ compareResult.oldPlanNo }} → v{{
                          compareResult.newVersionNo ?? 2
                        }}
                        {{ compareResult.newPlanNo }}
                      </strong>
                      <span class="plan-sub">
                        儿童：{{ compareResult.childName || '-' }}
                      </span>
                    </div>
                    <div class="compare-tags">
                      <BaseStatusTag
                        v-for="tag in compareSummaryTags"
                        :key="tag.label"
                        :text="tag.label"
                        :tone="tag.tone"
                      />
                    </div>

                    <div class="compare-section">
                      <div class="plan-group-title">基础字段差异</div>
                      <div
                        v-if="(compareResult.basicDiffs?.length ?? 0) === 0"
                        class="plan-empty"
                      >
                        基础字段无差异数据
                      </div>
                      <div v-else class="diff-table">
                        <div
                          v-for="diff in compareResult.basicDiffs"
                          :key="diff.field"
                          class="diff-row"
                          :class="{ 'diff-row--changed': diff.changed }"
                        >
                          <span class="diff-row__label">{{ diff.label }}</span>
                          <span class="diff-row__old">
                            {{ diff.oldValue || '-' }}
                          </span>
                          <span class="diff-row__arrow">→</span>
                          <span class="diff-row__new">
                            {{ diff.newValue || '-' }}
                          </span>
                        </div>
                      </div>
                    </div>

                    <div class="compare-section">
                      <div class="plan-group-title">
                        目标差异（新增 {{ compareResult.goalAddedCount ?? 0 }} /
                        删除 {{ compareResult.goalRemovedCount ?? 0 }} / 变更
                        {{ compareResult.goalChangedCount ?? 0 }}）
                      </div>
                      <div
                        v-if="(compareResult.goalDiffs?.length ?? 0) === 0"
                        class="plan-empty"
                      >
                        目标无差异
                      </div>
                      <div v-else class="compare-items">
                        <div
                          v-for="item in compareResult.goalDiffs"
                          :key="`${item.changeType}-${item.itemKey}`"
                          class="compare-item"
                        >
                          <div class="compare-item__head">
                            <BaseStatusTag
                              :text="changeLabel(item.changeType)"
                              :tone="changeTone(item.changeType)"
                            />
                            <strong>{{ item.title }}</strong>
                          </div>
                          <p v-if="item.summary" class="compare-item__summary">
                            {{ item.summary }}
                          </p>
                          <div
                            v-if="(item.changes?.length ?? 0) > 0"
                            class="diff-table"
                          >
                            <div
                              v-for="field in item.changes"
                              :key="field.field"
                              class="diff-row"
                              :class="{
                                'diff-row--changed': field.changed,
                              }"
                            >
                              <span class="diff-row__label">
                                {{ field.label }}
                              </span>
                              <span class="diff-row__old">
                                {{ field.oldValue || '-' }}
                              </span>
                              <span class="diff-row__arrow">→</span>
                              <span class="diff-row__new">
                                {{ field.newValue || '-' }}
                              </span>
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>

                    <div class="compare-section">
                      <div class="plan-group-title">
                        服务差异（新增
                        {{ compareResult.serviceAddedCount ?? 0 }} / 删除
                        {{ compareResult.serviceRemovedCount ?? 0 }} / 变更
                        {{ compareResult.serviceChangedCount ?? 0 }}）
                      </div>
                      <div
                        v-if="(compareResult.serviceDiffs?.length ?? 0) === 0"
                        class="plan-empty"
                      >
                        支持服务无差异
                      </div>
                      <div v-else class="compare-items">
                        <div
                          v-for="item in compareResult.serviceDiffs"
                          :key="`${item.changeType}-${item.itemKey}`"
                          class="compare-item"
                        >
                          <div class="compare-item__head">
                            <BaseStatusTag
                              :text="changeLabel(item.changeType)"
                              :tone="changeTone(item.changeType)"
                            />
                            <strong>{{ item.title }}</strong>
                          </div>
                          <p v-if="item.summary" class="compare-item__summary">
                            {{ item.summary }}
                          </p>
                          <div
                            v-if="(item.changes?.length ?? 0) > 0"
                            class="diff-table"
                          >
                            <div
                              v-for="field in item.changes"
                              :key="field.field"
                              class="diff-row"
                              :class="{
                                'diff-row--changed': field.changed,
                              }"
                            >
                              <span class="diff-row__label">
                                {{ field.label }}
                              </span>
                              <span class="diff-row__old">
                                {{ field.oldValue || '-' }}
                              </span>
                              <span class="diff-row__arrow">→</span>
                              <span class="diff-row__new">
                                {{ field.newValue || '-' }}
                              </span>
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </Spin>
          </TabPane>

          <TabPane key="meetings" tab="会议与阶段评量">
            <div class="plan-tab-body">
              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">
                    团队会议
                    <span class="plan-sub">
                      {{ detail.meetings?.length ?? 0 }} 次
                    </span>
                  </h3>
                  <div class="plan-card__actions">
                    <Button
                      v-if="canMeetingList"
                      size="small"
                      @click="goMeetings"
                    >
                      查看全部
                    </Button>
                    <Button
                      v-if="canMeetingAdd && isActive && isCurrent"
                      size="small"
                      type="primary"
                      @click="goMeetingCreate"
                    >
                      新建会议
                    </Button>
                  </div>
                </div>
                <div
                  v-if="(detail.meetings?.length ?? 0) === 0"
                  class="plan-empty"
                >
                  暂无关联团队会议
                </div>
                <div v-else class="simple-list">
                  <div
                    v-for="meeting in detail.meetings"
                    :key="String(meeting.id)"
                    class="simple-item"
                  >
                    <div class="simple-item__head">
                      <strong>{{ meeting.meetingNo || meeting.id }}</strong>
                      <span class="plan-sub">
                        {{ meeting.meetingTime || '-' }} · 版本 v{{
                          meeting.planVersion ?? 1
                        }}
                      </span>
                    </div>
                    <div class="simple-item__meta">
                      <span>主持人：{{ meeting.hostName || '-' }}</span>
                      <span>地点：{{ meeting.place || '-' }}</span>
                      <span>
                        监护人参加：{{
                          meeting.guardianAttended === '1'
                            ? '是'
                            : '否 / 未记录'
                        }}
                      </span>
                      <span>状态：{{ meetingStatusText(meeting.status) }}</span>
                    </div>
                    <p v-if="meeting.decision" class="simple-item__desc">
                      会议决议：{{ meeting.decision }}
                    </p>
                  </div>
                </div>
              </div>

              <div class="plan-card">
                <div class="plan-card__head">
                  <h3 class="plan-card__title">
                    阶段评量
                    <span class="plan-sub">
                      {{ detail.reviews?.length ?? 0 }} 次
                    </span>
                  </h3>
                  <div class="plan-card__actions">
                    <Button
                      v-if="canReviewList || canReviewCreate"
                      size="small"
                      type="primary"
                      @click="goReviews"
                    >
                      {{
                        canReviewCreate && isActive && isCurrent
                          ? '发起 / 查看评量'
                          : '查看评量'
                      }}
                    </Button>
                  </div>
                </div>
                <div
                  v-if="(detail.reviews?.length ?? 0) === 0"
                  class="plan-empty"
                >
                  暂无关联阶段评量
                </div>
                <div v-else class="simple-list">
                  <div
                    v-for="review in detail.reviews"
                    :key="String(review.id)"
                    class="simple-item"
                  >
                    <div class="simple-item__head">
                      <strong>{{ review.reviewNo || review.id }}</strong>
                      <span class="plan-sub">
                        {{ review.reviewDate || '-' }} · 版本 v{{
                          review.planVersion ?? 1
                        }}
                      </span>
                      <Button
                        v-if="canReviewList"
                        size="small"
                        type="link"
                        @click="goReviewDetail(review.id)"
                      >
                        进入评量
                      </Button>
                    </div>
                    <div class="simple-item__meta">
                      <span>评量人：{{ review.reviewerName || '-' }}</span>
                      <span>
                        总体达成率：{{ completionRateText(review.overallRate) }}
                      </span>
                      <span>状态：{{ reviewStatusText(review.status) }}</span>
                    </div>
                    <p v-if="review.comment" class="simple-item__desc">
                      整体说明：{{ review.comment }}
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </TabPane>
        </Tabs>
      </div>

      <div v-else-if="!loading" class="plan-empty">计划不存在或无权访问</div>
    </Spin>

    <!-- 审核弹窗 -->
    <Modal
      v-model:open="reviewOpen"
      :confirm-loading="reviewSaving"
      :title="reviewTitle"
      :width="520"
      @ok="submitReview"
    >
      <Form layout="vertical">
        <FormItem
          :label="reviewPass ? '审核意见（可选）' : '退回原因（必填）'"
          :required="!reviewPass"
        >
          <Textarea
            v-model:value="reviewComment"
            :maxlength="500"
            :rows="4"
            :placeholder="
              reviewPass
                ? '可填写审核意见'
                : '请具体说明需修改的内容，便于草稿编辑定位'
            "
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 签字弹窗 -->
    <Modal
      v-model:open="signOpen"
      :confirm-loading="signSaving"
      :width="620"
      title="签字生效（监护人签字 + 机构签发）"
      @ok="submitSign"
    >
      <Alert
        class="mb-3"
        message="必须同时完成监护人签字与机构签发方可生效；签字后计划锁定为已生效，不可直接修改。"
        show-icon
        type="info"
      />
      <Form :label-col="{ span: 6 }" layout="horizontal">
        <div class="sign-form-title">监护人签字</div>
        <FormItem label="监护人姓名" required>
          <Input
            v-model:value="signForm.guardianName"
            :maxlength="50"
            placeholder="请输入签字监护人姓名"
          />
        </FormItem>
        <FormItem label="与儿童关系" required>
          <Input
            v-model:value="signForm.guardianRelation"
            :maxlength="20"
            placeholder="如 母亲 / 父亲"
          />
        </FormItem>
        <FormItem label="签字时间" required>
          <Input
            v-model:value="signForm.guardianTime"
            placeholder="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <FormItem label="签字附件 ID" required>
          <Input
            v-model:value="signForm.guardianAttachmentId"
            placeholder="上传签字扫描件后的附件 ID"
          />
        </FormItem>
        <div class="sign-form-title">机构签发</div>
        <FormItem label="签发人姓名" required>
          <Input
            v-model:value="signForm.orgName"
            :maxlength="50"
            placeholder="请输入机构签发人姓名"
          />
        </FormItem>
        <FormItem label="签发时间" required>
          <Input
            v-model:value="signForm.orgTime"
            placeholder="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 修订弹窗 -->
    <Modal
      v-model:open="reviseOpen"
      :confirm-loading="reviseSaving"
      :width="520"
      title="发起修订"
      @ok="submitRevise"
    >
      <Alert
        class="mb-3"
        message="修订将复制当前版本的目标与服务生成新版本草稿，新版本生效后旧版本自动标记为「已修订」。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="修订原因" required>
          <Textarea
            v-model:value="reviseReason"
            :maxlength="200"
            :rows="3"
            placeholder="如 阶段评量后目标调整为更高频次"
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 结案弹窗 -->
    <Modal
      v-model:open="closeOpen"
      :confirm-loading="closeSaving"
      :width="520"
      title="计划结案"
      @ok="submitClose"
    >
      <Form layout="vertical">
        <FormItem label="结案总结" required>
          <Textarea
            v-model:value="closeSummary"
            :maxlength="2000"
            :rows="4"
            placeholder="总结周期内目标达成情况与后续安置 / 康复建议（禁用治愈、根治、疗效等词语）"
          />
        </FormItem>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.plan-detail,
.plan-tab-body {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
}

.plan-tab-body {
  gap: var(--base-space-4);
}

.plan-card {
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.plan-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--base-space-3);
}

.plan-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.plan-card__title {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.plan-sub {
  font-size: 12px;
  font-weight: 400;
  color: var(--base-muted);
}

.plan-empty {
  padding: var(--base-space-5);
  font-size: 13px;
  color: var(--base-muted);
  text-align: center;
  background: var(--base-primary-50);
  border: 1px dashed var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.plan-group-title {
  margin: var(--base-space-3) 0 var(--base-space-2);
  font-size: 12px;
  font-weight: 600;
  color: var(--base-muted);
}

.plan-group-title:first-child {
  margin-top: 0;
}

.source-assess {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  padding: var(--base-space-3);
  font-size: 13px;
  line-height: 1.6;
  color: var(--base-ink);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.source-assess__grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--base-space-2);
}

.source-assess__label {
  flex-shrink: 0;
  min-width: 72px;
  margin-right: var(--base-space-2);
  color: var(--base-muted);
}

.source-assess__dims,
.source-assess__row {
  display: flex;
  align-items: flex-start;
}

.source-assess__chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
}

.source-assess__chip {
  padding: 2px 8px;
  font-size: 12px;
  color: var(--base-primary-700);
  background: hsl(var(--card));
  border: 1px solid var(--base-primary-100);
  border-radius: 999px;
}

.goal-card,
.service-card,
.compare-item {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  padding: var(--base-space-3);
  margin-bottom: var(--base-space-2);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.goal-card:last-child,
.service-card:last-child,
.compare-item:last-child {
  margin-bottom: 0;
}

.goal-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
}

.goal-card__title,
.service-card__title,
.service-list {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.service-list {
  flex-direction: column;
  align-items: stretch;
}

.service-card__title {
  font-size: 13px;
  color: var(--base-ink);
}

.goal-card__no {
  font-weight: 600;
  color: var(--base-primary-700);
}

.goal-card__desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--base-ink);
}

.goal-card__fields {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px var(--base-space-3);
  font-size: 12px;
  color: var(--base-ink);
}

.goal-card__label {
  display: inline-block;
  min-width: 60px;
  color: var(--base-muted);
}

.goal-card__meta,
.service-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-muted);
}

.sign-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--base-space-3);
}

.sign-card {
  padding: var(--base-space-3);
  font-size: 13px;
  line-height: 1.8;
  color: var(--base-ink);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.sign-card__title {
  margin-bottom: 4px;
  font-weight: 600;
  color: var(--base-primary-700);
}

.board-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--base-space-3);
}

.board-metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.board-metric__label {
  font-size: 12px;
  color: var(--base-muted);
}

.board-metric__value {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.board-metric__hint {
  font-size: 12px;
  color: var(--base-muted);
}

.board-status-list,
.board-tips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  padding-left: 18px;
  margin: 0;
}

.board-status-item {
  display: flex;
  gap: var(--base-space-2);
  align-items: center;
  padding: 4px 10px;
  font-size: 12px;
  color: var(--base-ink);
  border: 1px solid var(--base-line);
  border-radius: 999px;
}

.board-goals {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.version-list,
.simple-list {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.version-item,
.simple-item {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: center;
  justify-content: space-between;
  padding: var(--base-space-3);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.simple-item {
  flex-direction: column;
  gap: 6px;
  align-items: stretch;
}

.version-item__main,
.simple-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.version-item__title,
.simple-item__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  font-size: 13px;
  color: var(--base-ink);
}

.version-item__meta,
.simple-item__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  font-size: 12px;
  color: var(--base-muted);
}

.version-item__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
}

.simple-item__desc {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-ink);
}

.compare-picker {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: flex-end;
}

.compare-picker__item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 240px;
}

.compare-picker__swap {
  margin-bottom: 0;
}

.compare-result {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding-top: var(--base-space-4);
  margin-top: var(--base-space-4);
  border-top: 1px dashed var(--base-line);
}

.compare-result__head,
.compare-item__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  font-size: 13px;
  color: var(--base-ink);
}

.compare-tags {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
}

.compare-section {
  display: flex;
  flex-direction: column;
}

.compare-items {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.compare-item__summary {
  margin: 0;
  font-size: 12px;
  color: var(--base-muted);
}

.diff-table {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.diff-row {
  display: grid;
  grid-template-columns: 120px minmax(0, 1fr) 20px minmax(0, 1fr);
  gap: var(--base-space-2);
  align-items: start;
  padding: 6px 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-ink);
  border-radius: var(--base-radius-sm);
}

.diff-row--changed {
  background: var(--base-primary-50);
}

.diff-row__label {
  color: var(--base-muted);
}

.diff-row__old {
  color: var(--base-muted);
  overflow-wrap: anywhere;
}

.diff-row__arrow {
  color: var(--base-muted);
  text-align: center;
}

.diff-row__new {
  font-weight: 500;
  color: var(--base-ink);
  overflow-wrap: anywhere;
}

.sign-form-title {
  margin: 4px 0 var(--base-space-2);
  font-size: 13px;
  font-weight: 600;
  color: var(--base-primary-700);
}

@media (max-width: 1100px) {
  .board-metrics,
  .source-assess__grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .goal-card__fields {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .board-metrics,
  .source-assess__grid,
  .goal-card__fields,
  .sign-grid {
    grid-template-columns: 1fr;
  }

  .diff-row {
    grid-template-columns: 1fr;
  }

  .diff-row__arrow {
    display: none;
  }
}
</style>
