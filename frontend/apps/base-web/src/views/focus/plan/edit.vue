<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusChild, FocusChildUserOption } from '#/api/focus/child';
import type {
  FocusPlanDetail,
  FocusPlanGoal,
  FocusPlanGoalForm,
  FocusPlanReferenceAssessment,
  FocusPlanService,
  FocusPlanServiceForm,
} from '#/api/focus/plan';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  DatePicker,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  getFocusChildListApi,
  getFocusChildOptionsApi,
} from '#/api/focus/child';
import {
  addFocusPlanGoalApi,
  addFocusPlanServiceApi,
  createFocusPlanDraftApi,
  deleteFocusPlanGoalApi,
  deleteFocusPlanServiceApi,
  getFocusPlanDetailApi,
  getFocusPlanReferenceAssessmentsApi,
  submitFocusPlanApi,
  updateFocusPlanDraftApi,
  updateFocusPlanGoalApi,
  updateFocusPlanServiceApi,
} from '#/api/focus/plan';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusPlanEdit' });

const PLAN_TYPE_FALLBACK = [
  { label: 'IEP', value: '1' },
  { label: 'IRP', value: '2' },
  { label: '送教上门教育康复方案', value: '3' },
];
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
const GOAL_TYPE_FALLBACK = [
  { label: '长期', value: '1' },
  { label: '短期', value: '2' },
];
const GOAL_TYPE_LABELS: Record<string, string> = { '1': '长期', '2': '短期' };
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
const MEASURE_FALLBACK = [
  { label: '观察量表', value: '1' },
  { label: '次数记录', value: '2' },
  { label: '测试', value: '3' },
  { label: '其他', value: '4' },
];
const MEASURE_LABELS: Record<string, string> = {
  '1': '观察量表',
  '2': '次数记录',
  '3': '测试',
  '4': '其他',
};
const SERVICE_TYPE_FALLBACK = [
  { label: '教育训练', value: '1' },
  { label: '康复训练', value: '2' },
  { label: '康复医疗', value: '3' },
  { label: '辅助器具', value: '4' },
  { label: '心理支持', value: '5' },
  { label: '家庭支持', value: '6' },
  { label: '其他', value: '7' },
];
const SERVICE_TYPE_LABELS: Record<string, string> = {
  '1': '教育训练',
  '2': '康复训练',
  '3': '康复医疗',
  '4': '辅助器具',
  '5': '心理支持',
  '6': '家庭支持',
  '7': '其他',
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

const planId = computed(() => String(route.query.id ?? ''));
const isCreate = computed(() => !planId.value);
const loading = ref(false);
const detail = ref<FocusPlanDetail>();
const editable = computed(
  () =>
    canEdit.value &&
    detail.value?.status === '0' &&
    detail.value?.isCurrent === '1',
);

const planTypeDict = ref<DictDataItem[]>([]);
const goalTypeDict = ref<DictDataItem[]>([]);
const measureDict = ref<DictDataItem[]>([]);
const serviceTypeDict = ref<DictDataItem[]>([]);
const planTypeOptions = computed(() =>
  planTypeDict.value.length > 0
    ? toOptions(planTypeDict.value)
    : PLAN_TYPE_FALLBACK,
);
const goalTypeOptions = computed(() =>
  goalTypeDict.value.length > 0
    ? toOptions(goalTypeDict.value)
    : GOAL_TYPE_FALLBACK,
);
const measureOptions = computed(() =>
  measureDict.value.length > 0
    ? toOptions(measureDict.value)
    : MEASURE_FALLBACK,
);
const serviceTypeOptions = computed(() =>
  serviceTypeDict.value.length > 0
    ? toOptions(serviceTypeDict.value)
    : SERVICE_TYPE_FALLBACK,
);

function planTypeText(value?: string) {
  return (
    dictLabel(planTypeDict.value, value) ||
    PLAN_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function planStatusText(value?: string) {
  return PLAN_STATUS_LABELS[value ?? ''] || value || '-';
}
function goalTypeText(value?: string) {
  return (
    dictLabel(goalTypeDict.value, value) ||
    GOAL_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function goalStatusText(value?: string) {
  return GOAL_STATUS_LABELS[value ?? ''] || value || '未开始';
}
function measureText(value?: string) {
  return (
    dictLabel(measureDict.value, value) ||
    MEASURE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function serviceTypeText(value?: string) {
  return (
    dictLabel(serviceTypeDict.value, value) ||
    SERVICE_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}

function pad(value: number) {
  return String(value).padStart(2, '0');
}
function formatDate(date: Date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}
function todayStr() {
  return formatDate(new Date());
}
function addMonthsStr(months: number) {
  const date = new Date();
  date.setMonth(date.getMonth() + months);
  return formatDate(date);
}

/* ===== 下拉选项 ===== */
const children = ref<FocusChild[]>([]);
const users = ref<FocusChildUserOption[]>([]);
const childOptions = computed(() =>
  children.value
    .filter((c) => c.status === '1')
    .map((c) => ({
      label: `${c.childNo || c.id} ${c.name || ''}`,
      value: c.id,
    })),
);
const userOptions = computed(() =>
  users.value.map((u) => ({
    label: `${u.nickName || u.userName}（${u.userName}）`,
    value: u.userId,
  })),
);
const assessmentOptions = ref<FocusPlanReferenceAssessment[]>([]);
const assessmentLoading = ref(false);
const assessmentSelectOptions = computed(() =>
  assessmentOptions.value.map((a) => ({
    label: `${a.assessmentNo || a.id} · ${a.assessDate || '-'} · 总分 ${
      a.totalScore ?? '-'
    }`,
    value: a.id,
  })),
);
const selectedAssessment = computed(() =>
  assessmentOptions.value.find(
    (a) => String(a.id) === String(basicForm.sourceAssessmentId ?? ''),
  ),
);

async function loadReferenceable(
  childId?: number | string,
  keepId?: number | string,
) {
  if (!childId) {
    assessmentOptions.value = [];
    return;
  }
  assessmentLoading.value = true;
  try {
    const list = await getFocusPlanReferenceAssessmentsApi(childId);
    assessmentOptions.value = list;
    const targetId = keepId ?? basicForm.sourceAssessmentId;
    if (
      targetId &&
      !list.some((item) => String(item.id) === String(targetId))
    ) {
      basicForm.sourceAssessmentId = undefined;
    }
  } catch {
    assessmentOptions.value = [];
  } finally {
    assessmentLoading.value = false;
  }
}

async function onChildChange(value: unknown) {
  basicForm.sourceAssessmentId = undefined;
  await loadReferenceable(value as number | string | undefined);
}

async function loadOptions() {
  const [childRes, optionRes] = await Promise.all([
    getFocusChildListApi(
      { currentPage: 1, pageSize: 200 },
      { status: '1' },
    ).catch(() => ({ items: [], total: 0 })),
    getFocusChildOptionsApi().catch(() => ({ depts: [], users: [] })),
  ]);
  children.value = childRes.items;
  users.value = optionRes.users;
}

/* ===== 基础信息表单 ===== */
const basicForm = reactive<{
  childId?: number | string;
  cycleEnd: string;
  cycleStart: string;
  nextReviewDate?: string;
  planType: string;
  remark: string;
  sourceAssessmentId?: number | string;
  summary: string;
}>({
  childId: undefined,
  cycleEnd: '',
  cycleStart: '',
  nextReviewDate: undefined,
  planType: '1',
  remark: '',
  sourceAssessmentId: undefined,
  summary: '',
});
const savingBasic = ref(false);
const submitting = ref(false);

function applyDetail(data: FocusPlanDetail) {
  basicForm.childId = data.childId;
  basicForm.planType = data.planType || '1';
  basicForm.cycleStart = data.cycleStart || '';
  basicForm.cycleEnd = data.cycleEnd || '';
  basicForm.nextReviewDate = data.nextReviewDate || undefined;
  basicForm.sourceAssessmentId = data.sourceAssessmentId;
  basicForm.summary = data.summary || '';
  basicForm.remark = data.remark || '';
}

function resetCreateForm() {
  detail.value = undefined;
  basicForm.childId = undefined;
  basicForm.planType = '1';
  basicForm.cycleStart = todayStr();
  basicForm.cycleEnd = addMonthsStr(6);
  basicForm.nextReviewDate = addMonthsStr(3);
  basicForm.sourceAssessmentId = undefined;
  basicForm.summary = '';
  basicForm.remark = '';
  assessmentOptions.value = [];
}

function validateBasic() {
  if (!basicForm.childId) {
    message.warning('请选择在训儿童');
    return false;
  }
  if (!basicForm.planType) {
    message.warning('请选择计划类型');
    return false;
  }
  if (!basicForm.cycleStart || !basicForm.cycleEnd) {
    message.warning('请选择计划周期');
    return false;
  }
  if (basicForm.cycleEnd < basicForm.cycleStart) {
    message.warning('计划周期结束日期不能早于开始日期');
    return false;
  }
  if (!basicForm.sourceAssessmentId) {
    message.warning('请选择引用评估（仅已完成复核的评估可引用）');
    return false;
  }
  return true;
}

async function saveBasic() {
  if (!editable.value) {
    message.warning('仅当前草稿版本可编辑');
    return;
  }
  if (!validateBasic()) return;
  const sourceAssessmentId = basicForm.sourceAssessmentId;
  if (!sourceAssessmentId) return;
  savingBasic.value = true;
  try {
    await updateFocusPlanDraftApi({
      id: planId.value,
      cycleStart: basicForm.cycleStart,
      cycleEnd: basicForm.cycleEnd,
      nextReviewDate: basicForm.nextReviewDate || undefined,
      sourceAssessmentId,
      summary: basicForm.summary.trim() || undefined,
      remark: basicForm.remark.trim() || undefined,
    });
    message.success('基础信息已保存');
    await loadDetail(false);
  } finally {
    savingBasic.value = false;
  }
}

async function createDraft() {
  if (!validateBasic()) return;
  const childId = basicForm.childId;
  const sourceAssessmentId = basicForm.sourceAssessmentId;
  if (!childId || !sourceAssessmentId) return;
  savingBasic.value = true;
  try {
    const id = await createFocusPlanDraftApi({
      childId,
      planType: basicForm.planType,
      cycleStart: basicForm.cycleStart,
      cycleEnd: basicForm.cycleEnd,
      nextReviewDate: basicForm.nextReviewDate || undefined,
      sourceAssessmentId,
      summary: basicForm.summary.trim() || undefined,
      remark: basicForm.remark.trim() || undefined,
    });
    message.success('计划草稿已创建，请继续添加目标与服务项目');
    if (id) {
      await router.replace({
        path: '/focus/plan/edit',
        query: { id: String(id) },
      });
    }
  } finally {
    savingBasic.value = false;
  }
}

async function loadDetail(applyBasic = true) {
  if (!planId.value) return;
  loading.value = true;
  try {
    const data = await getFocusPlanDetailApi(planId.value);
    detail.value = data;
    if (applyBasic) {
      applyDetail(data);
    }
    await Promise.all([
      loadOptions(),
      loadReferenceable(data.childId, data.sourceAssessmentId),
    ]);
  } catch {
    detail.value = undefined;
  } finally {
    loading.value = false;
  }
}

async function refreshDetail() {
  if (!planId.value) return;
  try {
    detail.value = await getFocusPlanDetailApi(planId.value);
  } catch {
    detail.value = undefined;
  }
}

async function loadPage() {
  if (isCreate.value) {
    loading.value = false;
    resetCreateForm();
    await loadOptions();
    return;
  }
  await loadDetail(true);
}

function confirmSubmit() {
  if (!detail.value) return;
  if (!detail.value.goals?.some((g) => g.goalType === '1')) {
    message.warning('请至少添加 1 条长期目标');
    return;
  }
  if (!detail.value.goals?.some((g) => g.goalType === '2')) {
    message.warning('请至少添加 1 条短期目标');
    return;
  }
  Modal.confirm({
    content:
      '提交后将进入「待审议」，草稿不可再直接编辑。请确认目标量化字段完整、内容不含疗效承诺等禁用词。',
    okText: '确认提交',
    title: '提交审议',
    onOk: async () => {
      submitting.value = true;
      try {
        await submitFocusPlanApi(planId.value);
        message.success('已提交审议');
        await router.push({
          path: '/focus/plan/detail',
          query: { id: planId.value },
        });
      } finally {
        submitting.value = false;
      }
    },
  });
}

function backToList() {
  router.push({ path: '/focus/plan/index' });
}

function goDetail() {
  router.push({ path: '/focus/plan/detail', query: { id: planId.value } });
}

/* ===== 目标编辑 ===== */
const longGoals = computed(
  () => detail.value?.goals?.filter((g) => g.goalType === '1') ?? [],
);
const shortGoals = computed(
  () => detail.value?.goals?.filter((g) => g.goalType === '2') ?? [],
);
const goalOpen = ref(false);
const goalSaving = ref(false);
const goalEditing = ref<FocusPlanGoal>();
const goalForm = reactive<FocusPlanGoalForm>({
  baselineValue: '',
  dimensionCode: '',
  endDate: '',
  goalDesc: '',
  goalType: '2',
  measureFreq: '',
  measureMethod: '1',
  ownerUserId: undefined,
  planId: undefined,
  remark: '',
  startDate: '',
  targetValue: '',
});
const goalModalTitle = computed(() =>
  goalEditing.value
    ? `编辑${goalTypeText(goalForm.goalType)}目标`
    : `新增${goalTypeText(goalForm.goalType)}目标`,
);

function openGoal(goalType: string, goal?: FocusPlanGoal) {
  if (!editable.value) {
    message.warning('仅草稿版本可编辑目标');
    return;
  }
  goalEditing.value = goal;
  goalForm.planId = planId.value;
  goalForm.goalType = goal?.goalType ?? goalType;
  goalForm.dimensionCode = goal?.dimensionCode ?? '';
  goalForm.goalDesc = goal?.goalDesc ?? '';
  goalForm.baselineValue = goal?.baselineValue ?? '';
  goalForm.targetValue = goal?.targetValue ?? '';
  goalForm.measureMethod = goal?.measureMethod ?? '1';
  goalForm.measureFreq = goal?.measureFreq ?? '';
  goalForm.ownerUserId = goal?.ownerUserId ?? undefined;
  goalForm.startDate = goal?.startDate ?? todayStr();
  goalForm.endDate = goal?.endDate ?? addMonthsStr(1);
  goalForm.remark = goal?.remark ?? '';
  goalForm.status = goal?.status ?? '1';
  goalForm.sortOrder = goal?.sortOrder;
  goalOpen.value = true;
}

function validateGoal() {
  if (!goalForm.goalType) {
    message.warning('请选择目标类型');
    return false;
  }
  if (!goalForm.goalDesc.trim()) {
    message.warning('请输入目标描述');
    return false;
  }
  if (
    goalForm.startDate &&
    goalForm.endDate &&
    goalForm.endDate < goalForm.startDate
  ) {
    message.warning('目标结束日期不能早于开始日期');
    return false;
  }
  return true;
}

async function saveGoal() {
  if (!validateGoal()) return;
  goalSaving.value = true;
  try {
    const payload: FocusPlanGoalForm = {
      id: goalEditing.value?.id,
      planId: planId.value,
      goalType: goalForm.goalType,
      dimensionCode: goalForm.dimensionCode?.trim() || undefined,
      goalDesc: goalForm.goalDesc.trim(),
      baselineValue: goalForm.baselineValue?.trim() || undefined,
      targetValue: goalForm.targetValue?.trim() || undefined,
      measureMethod: goalForm.measureMethod || undefined,
      measureFreq: goalForm.measureFreq?.trim() || undefined,
      ownerUserId: goalForm.ownerUserId || undefined,
      startDate: goalForm.startDate || undefined,
      endDate: goalForm.endDate || undefined,
      remark: goalForm.remark?.trim() || undefined,
      status: goalForm.status || undefined,
      sortOrder: goalForm.sortOrder,
    };
    if (goalEditing.value?.id) {
      await updateFocusPlanGoalApi(payload);
      message.success('目标已更新');
    } else {
      await addFocusPlanGoalApi(payload);
      message.success('目标已新增');
    }
    goalOpen.value = false;
    await refreshDetail();
  } finally {
    goalSaving.value = false;
  }
}

function confirmDeleteGoal(goal: FocusPlanGoal) {
  if (!goal.id) {
    message.warning('目标 ID 缺失，无法删除');
    return;
  }
  const goalId = goal.id;
  Modal.confirm({
    content: `确认删除${goalTypeText(goal.goalType)}目标「${goal.goalDesc ?? ''}」？`,
    okText: '删除',
    okType: 'danger',
    title: '删除目标',
    onOk: async () => {
      await deleteFocusPlanGoalApi(goalId);
      message.success('目标已删除');
      await refreshDetail();
    },
  });
}

/* ===== 支持服务编辑 ===== */
const serviceOpen = ref(false);
const serviceSaving = ref(false);
const serviceEditing = ref<FocusPlanService>();
const serviceForm = reactive<FocusPlanServiceForm>({
  durationMin: 30,
  endDate: '',
  freqDesc: '',
  place: '',
  planId: undefined,
  provider: '',
  remark: '',
  serviceName: '',
  serviceType: '2',
  startDate: '',
});
const serviceModalTitle = computed(() =>
  serviceEditing.value ? '编辑支持服务' : '新增支持服务',
);

function openService(service?: FocusPlanService) {
  if (!editable.value) {
    message.warning('仅草稿版本可编辑服务项目');
    return;
  }
  serviceEditing.value = service;
  serviceForm.planId = planId.value;
  serviceForm.serviceType = service?.serviceType ?? '2';
  serviceForm.serviceName = service?.serviceName ?? '';
  serviceForm.freqDesc = service?.freqDesc ?? '';
  serviceForm.durationMin = service?.durationMin ?? 30;
  serviceForm.provider = service?.provider ?? '';
  serviceForm.place = service?.place ?? '';
  serviceForm.startDate = service?.startDate ?? todayStr();
  serviceForm.endDate = service?.endDate ?? addMonthsStr(3);
  serviceForm.remark = service?.remark ?? '';
  serviceOpen.value = true;
}

function validateService() {
  if (!serviceForm.serviceType) {
    message.warning('请选择服务类型');
    return false;
  }
  if (!serviceForm.serviceName.trim()) {
    message.warning('请输入服务名称');
    return false;
  }
  if (
    serviceForm.startDate &&
    serviceForm.endDate &&
    serviceForm.endDate < serviceForm.startDate
  ) {
    message.warning('服务结束日期不能早于开始日期');
    return false;
  }
  return true;
}

async function saveService() {
  if (!validateService()) return;
  serviceSaving.value = true;
  try {
    const payload: FocusPlanServiceForm = {
      id: serviceEditing.value?.id,
      planId: planId.value,
      serviceType: serviceForm.serviceType,
      serviceName: serviceForm.serviceName.trim(),
      freqDesc: serviceForm.freqDesc?.trim() || undefined,
      durationMin: serviceForm.durationMin || undefined,
      provider: serviceForm.provider?.trim() || undefined,
      place: serviceForm.place?.trim() || undefined,
      startDate: serviceForm.startDate || undefined,
      endDate: serviceForm.endDate || undefined,
      remark: serviceForm.remark?.trim() || undefined,
    };
    if (serviceEditing.value?.id) {
      await updateFocusPlanServiceApi(payload);
      message.success('服务项目已更新');
    } else {
      await addFocusPlanServiceApi(payload);
      message.success('服务项目已新增');
    }
    serviceOpen.value = false;
    await refreshDetail();
  } finally {
    serviceSaving.value = false;
  }
}

function confirmDeleteService(service: FocusPlanService) {
  if (!service.id) {
    message.warning('服务项目 ID 缺失，无法删除');
    return;
  }
  const serviceId = service.id;
  Modal.confirm({
    content: `确认删除服务项目「${service.serviceName ?? ''}」？`,
    okText: '删除',
    okType: 'danger',
    title: '删除支持服务',
    onOk: async () => {
      await deleteFocusPlanServiceApi(serviceId);
      message.success('服务项目已删除');
      await refreshDetail();
    },
  });
}

onMounted(async () => {
  const [typeDict, gTypeDict, mDict, sDict] = await Promise.all([
    getDictsApi('focus_plan_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_goal_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_measure_method').catch((): DictDataItem[] => []),
    getDictsApi('focus_service_type').catch((): DictDataItem[] => []),
  ]);
  planTypeDict.value = typeDict;
  goalTypeDict.value = gTypeDict;
  measureDict.value = mDict;
  serviceTypeDict.value = sDict;
});

watch(
  planId,
  () => {
    void loadPage();
  },
  { immediate: true },
);
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="backToList">返回列表</Button>
      <span class="ml-2 text-base font-medium">
        {{
          isCreate
            ? '新建个别化计划'
            : detail
              ? `编辑 ${detail.planNo} · ${detail.childName ?? ''}`
              : '编辑计划'
        }}
      </span>
      <BaseStatusTag
        v-if="detail"
        class="ml-2"
        :text="`v${detail.versionNo ?? 1} ${planStatusText(detail.status)}`"
        :tone="PLAN_STATUS_TONE[detail.status ?? ''] ?? 'blue'"
      />
      <template v-if="!isCreate">
        <Button class="ml-2" @click="goDetail">查看详情</Button>
        <Button class="ml-2" :loading="loading" @click="loadDetail(false)">
          刷新
        </Button>
        <Button
          v-if="editable && canSubmit"
          class="ml-2"
          :loading="submitting"
          type="primary"
          @click="confirmSubmit"
        >
          提交审议
        </Button>
      </template>
    </div>

    <Spin :spinning="loading">
      <!-- 新建草稿：先录入基础信息与评估依据 -->
      <div v-if="isCreate" class="plan-edit-card plan-create">
        <div class="plan-edit-card__head">
          <h3 class="plan-edit-card__title">计划基础信息</h3>
          <span class="plan-edit-hint">
            创建草稿后进入三栏编辑器，继续配置长期 / 短期目标与服务项目
          </span>
        </div>
        <Alert
          class="mb-3"
          message="仅「已完成复核」的评估可作为计划依据；同一儿童同一计划类型仅允许存在 1 条已生效 / 执行中 / 待复评计划（IEP 与 IRP 可并行）。"
          show-icon
          type="info"
        />
        <Form :label-col="{ span: 5 }" layout="horizontal">
          <div class="plan-form-grid">
            <FormItem label="在训儿童" required>
              <Select
                v-model:value="basicForm.childId"
                :options="childOptions"
                option-filter-prop="label"
                placeholder="请选择在训儿童"
                show-search
                @change="onChildChange"
              />
            </FormItem>
            <FormItem label="计划类型" required>
              <Select
                v-model:value="basicForm.planType"
                :options="planTypeOptions"
                placeholder="请选择计划类型"
              />
            </FormItem>
            <FormItem label="周期开始" required>
              <DatePicker
                v-model:value="basicForm.cycleStart"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
            <FormItem label="周期结束" required>
              <DatePicker
                v-model:value="basicForm.cycleEnd"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
            <FormItem label="下次评量日期">
              <DatePicker
                v-model:value="basicForm.nextReviewDate"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
            <FormItem label="引用评估" required>
              <Select
                v-model:value="basicForm.sourceAssessmentId"
                :disabled="!basicForm.childId"
                :loading="assessmentLoading"
                :options="assessmentSelectOptions"
                placeholder="请先选择儿童，再选择已完成评估"
              />
            </FormItem>
          </div>
          <FormItem label="现状与需求摘要">
            <Textarea
              v-model:value="basicForm.summary"
              :maxlength="2000"
              :rows="3"
              placeholder="结合评估结果描述儿童现状、优势与主要需求（不建议写入疗效承诺）"
              show-count
            />
          </FormItem>
          <FormItem label="备注">
            <Textarea
              v-model:value="basicForm.remark"
              :maxlength="500"
              :rows="2"
              placeholder="可选"
            />
          </FormItem>
        </Form>
        <div v-if="selectedAssessment" class="assessment-preview">
          <div class="assessment-preview__head">
            <strong>{{ selectedAssessment.assessmentNo }}</strong>
            <span>
              {{ selectedAssessment.assessDate }} · 总分
              {{ selectedAssessment.totalScore ?? '-' }} · 评估人
              {{ selectedAssessment.assessorName || '-' }}
            </span>
          </div>
          <div class="assessment-preview__row">
            <span class="assessment-preview__label">优势</span>
            <span>{{ selectedAssessment.strengths || '-' }}</span>
          </div>
          <div class="assessment-preview__row">
            <span class="assessment-preview__label">关注点</span>
            <span>{{ selectedAssessment.concerns || '-' }}</span>
          </div>
        </div>
        <div class="plan-create__footer">
          <Button @click="backToList">取消</Button>
          <Button :loading="savingBasic" type="primary" @click="createDraft">
            创建草稿
          </Button>
        </div>
      </div>

      <!-- 三栏编辑器 -->
      <template v-else-if="detail">
        <Alert
          v-if="!editable"
          class="mb-3"
          message="当前计划不是可编辑的草稿版本（或账号缺少编辑权限），本页仅展示只读信息，请前往详情页查看与办理后续流程。"
          show-icon
          type="warning"
        />
        <Alert
          v-else-if="detail.rejectReason"
          class="mb-3"
          :message="`审核退回原因：${detail.rejectReason}`"
          show-icon
          type="warning"
        />

        <div class="plan-edit-grid">
          <!-- 左：基础信息 -->
          <div class="plan-edit-card">
            <div class="plan-edit-card__head">
              <h3 class="plan-edit-card__title">基础信息</h3>
              <span class="plan-edit-hint">
                {{ planTypeText(detail.planType) }} · v{{
                  detail.versionNo ?? 1
                }}
              </span>
            </div>
            <Form :label-col="{ span: 7 }" layout="horizontal">
              <FormItem label="儿童">
                <span class="plan-readonly-value">
                  {{ detail.childName || '-' }}
                  <span v-if="detail.childNo" class="plan-edit-hint">
                    （{{ detail.childNo }}）
                  </span>
                </span>
              </FormItem>
              <FormItem label="计划编号">
                <span class="plan-readonly-value">{{ detail.planNo }}</span>
              </FormItem>
              <FormItem label="计划类型">
                <span class="plan-readonly-value">
                  {{ planTypeText(detail.planType) }}
                </span>
              </FormItem>
              <FormItem label="周期开始" required>
                <DatePicker
                  v-model:value="basicForm.cycleStart"
                  :disabled="!editable"
                  class="w-full"
                  value-format="YYYY-MM-DD"
                />
              </FormItem>
              <FormItem label="周期结束" required>
                <DatePicker
                  v-model:value="basicForm.cycleEnd"
                  :disabled="!editable"
                  class="w-full"
                  value-format="YYYY-MM-DD"
                />
              </FormItem>
              <FormItem label="下次评量">
                <DatePicker
                  v-model:value="basicForm.nextReviewDate"
                  :disabled="!editable"
                  class="w-full"
                  value-format="YYYY-MM-DD"
                />
              </FormItem>
              <FormItem label="引用评估" required>
                <Select
                  v-model:value="basicForm.sourceAssessmentId"
                  :disabled="!editable || assessmentLoading"
                  :loading="assessmentLoading"
                  :options="assessmentSelectOptions"
                  placeholder="选择已完成复核的评估"
                />
              </FormItem>
              <FormItem label="现状与需求摘要">
                <Textarea
                  v-model:value="basicForm.summary"
                  :disabled="!editable"
                  :maxlength="2000"
                  :rows="3"
                  placeholder="结合评估结果描述现状、优势与需求"
                  show-count
                />
              </FormItem>
              <FormItem label="备注">
                <Textarea
                  v-model:value="basicForm.remark"
                  :disabled="!editable"
                  :maxlength="500"
                  :rows="2"
                  placeholder="可选"
                />
              </FormItem>
            </Form>

            <div v-if="selectedAssessment" class="assessment-preview">
              <div class="assessment-preview__head">
                <strong>{{ selectedAssessment.assessmentNo }}</strong>
                <span>
                  {{ selectedAssessment.assessDate }} · 总分
                  {{ selectedAssessment.totalScore ?? '-' }}
                </span>
              </div>
              <div class="assessment-preview__row">
                <span class="assessment-preview__label">优势</span>
                <span>{{ selectedAssessment.strengths || '-' }}</span>
              </div>
              <div class="assessment-preview__row">
                <span class="assessment-preview__label">关注点</span>
                <span>{{ selectedAssessment.concerns || '-' }}</span>
              </div>
            </div>

            <div v-if="editable" class="plan-edit-card__footer">
              <Button :loading="savingBasic" type="primary" @click="saveBasic">
                保存基础信息
              </Button>
            </div>
          </div>

          <!-- 中：目标 -->
          <div class="plan-edit-card">
            <div class="plan-edit-card__head">
              <h3 class="plan-edit-card__title">
                目标
                <span class="plan-edit-count">
                  长期 {{ longGoals.length }} / 短期 {{ shortGoals.length }}
                </span>
              </h3>
              <div v-if="editable" class="plan-edit-actions">
                <Button size="small" @click="openGoal('1')">
                  + 长期目标
                </Button>
                <Button size="small" type="primary" @click="openGoal('2')">
                  + 短期目标
                </Button>
              </div>
            </div>
            <Alert
              class="mb-3"
              message="短期目标须完整填写 6 项量化字段：基线值、目标值、测量方式、评量频次、责任人、起止日期；禁用「治愈 / 根治 / 疗效」等表述。"
              show-icon
              type="info"
            />

            <div v-if="longGoals.length === 0" class="plan-empty">
              尚未配置长期目标
            </div>
            <div v-else class="plan-section">
              <div class="plan-section__title">
                长期目标（{{ longGoals.length }}）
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
                      tone="purple"
                    />
                    <BaseStatusTag
                      :text="goalStatusText(goal.status)"
                      :tone="GOAL_STATUS_TONE[goal.status ?? '1'] ?? 'amber'"
                    />
                    <BaseStatusTag
                      v-if="goal.overdue"
                      :text="`超期 ${goal.overdueDays ?? 0} 天`"
                      tone="red"
                    />
                  </div>
                  <div v-if="editable" class="goal-card__actions">
                    <Button
                      size="small"
                      type="link"
                      @click="openGoal('1', goal)"
                    >
                      编辑
                    </Button>
                    <Button
                      danger
                      size="small"
                      type="link"
                      @click="confirmDeleteGoal(goal)"
                    >
                      删除
                    </Button>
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
            </div>

            <div v-if="shortGoals.length === 0" class="plan-empty">
              尚未配置短期目标
            </div>
            <div v-else class="plan-section">
              <div class="plan-section__title">
                短期目标（{{ shortGoals.length }}）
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
                      tone="teal"
                    />
                    <BaseStatusTag
                      :text="goalStatusText(goal.status)"
                      :tone="GOAL_STATUS_TONE[goal.status ?? '1'] ?? 'amber'"
                    />
                    <BaseStatusTag
                      v-if="goal.overdue"
                      :text="`超期 ${goal.overdueDays ?? 0} 天`"
                      tone="red"
                    />
                  </div>
                  <div v-if="editable" class="goal-card__actions">
                    <Button
                      size="small"
                      type="link"
                      @click="openGoal('2', goal)"
                    >
                      编辑
                    </Button>
                    <Button
                      danger
                      size="small"
                      type="link"
                      @click="confirmDeleteGoal(goal)"
                    >
                      删除
                    </Button>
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
                      {{ goal.startDate || '-' }} ~ {{ goal.endDate || '-' }}
                    </span>
                  </div>
                </div>
                <div v-if="goal.remark" class="goal-card__meta">
                  备注：{{ goal.remark }}
                </div>
              </div>
            </div>
          </div>

          <!-- 右：支持服务 -->
          <div class="plan-edit-card">
            <div class="plan-edit-card__head">
              <h3 class="plan-edit-card__title">
                支持服务
                <span class="plan-edit-count">
                  {{ detail.services?.length ?? 0 }} 项
                </span>
              </h3>
              <Button
                v-if="editable"
                size="small"
                type="primary"
                @click="openService()"
              >
                + 新增服务
              </Button>
            </div>
            <Alert
              class="mb-3"
              message="记录计划周期内的教育训练、康复训练、家庭支持等服务内容与频次。"
              show-icon
              type="info"
            />
            <div v-if="(detail.services?.length ?? 0) === 0" class="plan-empty">
              尚未配置支持服务
            </div>
            <div v-else class="plan-section">
              <div
                v-for="service in detail.services"
                :key="String(service.id)"
                class="service-card"
              >
                <div class="service-card__head">
                  <div class="service-card__title">
                    <BaseStatusTag
                      :text="serviceTypeText(service.serviceType)"
                      tone="blue"
                    />
                    <strong>{{ service.serviceName }}</strong>
                  </div>
                  <div v-if="editable" class="goal-card__actions">
                    <Button
                      size="small"
                      type="link"
                      @click="openService(service)"
                    >
                      编辑
                    </Button>
                    <Button
                      danger
                      size="small"
                      type="link"
                      @click="confirmDeleteService(service)"
                    >
                      删除
                    </Button>
                  </div>
                </div>
                <div class="service-card__meta">
                  <span v-if="service.freqDesc">
                    频次：{{ service.freqDesc }}
                  </span>
                  <span v-if="service.durationMin">
                    时长：{{ service.durationMin }} 分钟
                  </span>
                  <span v-if="service.provider">
                    提供方：{{ service.provider }}
                  </span>
                  <span v-if="service.place">场所：{{ service.place }}</span>
                  <span v-if="service.startDate || service.endDate">
                    {{ service.startDate || '-' }} ~
                    {{ service.endDate || '-' }}
                  </span>
                  <span v-if="service.remark">备注：{{ service.remark }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>

      <div v-else-if="!loading" class="plan-empty">计划不存在或无权访问</div>
    </Spin>

    <!-- 目标弹窗 -->
    <Modal
      v-model:open="goalOpen"
      :confirm-loading="goalSaving"
      :title="goalModalTitle"
      :width="640"
      @ok="saveGoal"
    >
      <Form :label-col="{ span: 6 }" layout="horizontal">
        <FormItem label="目标类型" required>
          <Select
            v-model:value="goalForm.goalType"
            :options="goalTypeOptions"
            placeholder="请选择目标类型"
          />
        </FormItem>
        <FormItem label="维度编码">
          <Input
            v-model:value="goalForm.dimensionCode"
            :maxlength="20"
            placeholder="如 D1（可选，对应评估维度编码）"
          />
        </FormItem>
        <FormItem label="目标描述" required>
          <Textarea
            v-model:value="goalForm.goalDesc"
            :maxlength="500"
            :rows="2"
            placeholder="使用可观察、可评量的正向表述，禁用治愈 / 根治 / 疗效等词语"
          />
        </FormItem>
        <template v-if="goalForm.goalType === '2'">
          <div class="goal-modal-tip">
            短期目标提交审议前须完整填写以下 6
            项量化字段（草稿阶段可先保存，提交时由系统校验）。
          </div>
          <div class="goal-form-grid">
            <FormItem label="基线值">
              <Input
                v-model:value="goalForm.baselineValue"
                :maxlength="100"
                placeholder="如 3 分钟"
              />
            </FormItem>
            <FormItem label="目标值">
              <Input
                v-model:value="goalForm.targetValue"
                :maxlength="100"
                placeholder="如 10 分钟"
              />
            </FormItem>
            <FormItem label="测量方式">
              <Select
                v-model:value="goalForm.measureMethod"
                :options="measureOptions"
                placeholder="请选择测量方式"
              />
            </FormItem>
            <FormItem label="评量频次">
              <Input
                v-model:value="goalForm.measureFreq"
                :maxlength="50"
                placeholder="如 每周 1 次"
              />
            </FormItem>
            <FormItem label="责任人">
              <Select
                v-model:value="goalForm.ownerUserId"
                :options="userOptions"
                option-filter-prop="label"
                placeholder="请选择责任人"
                show-search
              />
            </FormItem>
          </div>
          <div class="goal-form-grid">
            <FormItem label="开始日期">
              <DatePicker
                v-model:value="goalForm.startDate"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
            <FormItem label="结束日期">
              <DatePicker
                v-model:value="goalForm.endDate"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
          </div>
        </template>
        <template v-else>
          <div class="goal-form-grid">
            <FormItem label="责任人">
              <Select
                v-model:value="goalForm.ownerUserId"
                :options="userOptions"
                option-filter-prop="label"
                placeholder="可选"
                show-search
              />
            </FormItem>
            <FormItem label="结束日期">
              <DatePicker
                v-model:value="goalForm.endDate"
                class="w-full"
                value-format="YYYY-MM-DD"
              />
            </FormItem>
          </div>
        </template>
        <FormItem label="备注">
          <Input
            v-model:value="goalForm.remark"
            :maxlength="200"
            placeholder="可选"
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 服务弹窗 -->
    <Modal
      v-model:open="serviceOpen"
      :confirm-loading="serviceSaving"
      :title="serviceModalTitle"
      :width="600"
      @ok="saveService"
    >
      <Form :label-col="{ span: 6 }" layout="horizontal">
        <FormItem label="服务类型" required>
          <Select
            v-model:value="serviceForm.serviceType"
            :options="serviceTypeOptions"
            placeholder="请选择服务类型"
          />
        </FormItem>
        <FormItem label="服务名称" required>
          <Input
            v-model:value="serviceForm.serviceName"
            :maxlength="100"
            placeholder="如 一对一注意力训练"
          />
        </FormItem>
        <div class="goal-form-grid">
          <FormItem label="频次说明">
            <Input
              v-model:value="serviceForm.freqDesc"
              :maxlength="50"
              placeholder="如 每周 2 次"
            />
          </FormItem>
          <FormItem label="单次时长">
            <InputNumber
              v-model:value="serviceForm.durationMin"
              :max="600"
              :min="1"
              addon-after="分钟"
              class="w-full"
            />
          </FormItem>
          <FormItem label="提供方">
            <Input
              v-model:value="serviceForm.provider"
              :maxlength="100"
              placeholder="如 康复治疗师"
            />
          </FormItem>
          <FormItem label="场所">
            <Input
              v-model:value="serviceForm.place"
              :maxlength="50"
              placeholder="如 训练室"
            />
          </FormItem>
          <FormItem label="开始日期">
            <DatePicker
              v-model:value="serviceForm.startDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="结束日期">
            <DatePicker
              v-model:value="serviceForm.endDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
        </div>
        <FormItem label="备注">
          <Input
            v-model:value="serviceForm.remark"
            :maxlength="200"
            placeholder="可选"
          />
        </FormItem>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.plan-edit-card {
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.plan-edit-grid {
  display: grid;
  grid-template-columns: minmax(260px, 0.95fr) minmax(340px, 1.35fr) minmax(
      280px,
      1fr
    );
  gap: var(--base-space-4);
  align-items: start;
}

.plan-create {
  max-width: 980px;
}

.plan-create__footer {
  display: flex;
  gap: var(--base-space-2);
  justify-content: flex-end;
  margin-top: var(--base-space-4);
}

.plan-form-grid,
.goal-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--base-space-4);
}

.plan-edit-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--base-space-3);
}

.plan-edit-card__title {
  display: flex;
  gap: var(--base-space-2);
  align-items: baseline;
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.plan-edit-card__footer {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--base-space-3);
}

.plan-edit-hint {
  font-size: 12px;
  color: var(--base-muted);
}

.plan-edit-count {
  font-size: 12px;
  font-weight: 400;
  color: var(--base-muted);
}

.plan-edit-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
}

.plan-readonly-value {
  font-size: 13px;
  color: var(--base-ink);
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

.plan-section {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.plan-section + .plan-section {
  margin-top: var(--base-space-3);
}

.plan-section__title {
  font-size: 12px;
  font-weight: 600;
  color: var(--base-muted);
}

.goal-card,
.service-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  padding: var(--base-space-3);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.goal-card__head,
.service-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
}

.goal-card__title,
.service-card__title {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  font-size: 13px;
  color: var(--base-ink);
}

.goal-card__no {
  font-weight: 600;
  color: var(--base-primary-700);
}

.goal-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
}

.goal-card__desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--base-ink);
}

.goal-card__fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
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

.goal-modal-tip {
  padding: var(--base-space-2) var(--base-space-3);
  margin-bottom: var(--base-space-3);
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-muted);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.assessment-preview {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: var(--base-space-3);
  margin-top: var(--base-space-3);
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-ink);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.assessment-preview__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
  justify-content: space-between;
  font-size: 13px;
}

.assessment-preview__row {
  display: flex;
  gap: var(--base-space-2);
}

.assessment-preview__label {
  flex-shrink: 0;
  min-width: 48px;
  color: var(--base-muted);
}

@media (max-width: 1280px) {
  .plan-edit-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .plan-edit-grid > :first-child {
    grid-column: 1 / -1;
  }
}

@media (max-width: 900px) {
  .plan-edit-grid,
  .plan-form-grid,
  .goal-form-grid {
    grid-template-columns: 1fr;
  }

  .plan-edit-grid > :first-child {
    grid-column: auto;
  }
}
</style>
