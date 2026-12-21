<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type { FocusPlan, FocusPlanDetail } from '#/api/focus/plan';
import type {
  FocusTrainingPlanForm,
  FocusTrainingPlanItem,
  FocusTrainingPlanResolveForm,
} from '#/api/focus/training';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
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
  Textarea,
} from 'ant-design-vue';

import {
  getFocusChildListApi,
  getFocusChildOptionsApi,
} from '#/api/focus/child';
import { getFocusPlanDetailApi, getFocusPlanListApi } from '#/api/focus/plan';
import {
  addFocusTrainingPlanApi,
  disableFocusTrainingPlanApi,
  getFocusLevelListApi,
  getFocusTrainingPlanListApi,
  resolveFocusTrainingPlanChangeApi,
  updateFocusTrainingPlanApi,
} from '#/api/focus/training';

defineOptions({ name: 'FocusTrainingPlanList' });

const STATUS_OPTIONS = [
  { label: '生效', value: '1' },
  { label: '停用', value: '2' },
  { label: '已作废', value: '3' },
];
const STATUS_LABELS: Record<string, string> = {
  '1': '生效',
  '2': '停用',
  '3': '已作废',
};
const EXEC_OPTIONS = [
  { label: '未开始', value: '0' },
  { label: '进行中', value: '1' },
  { label: '已完成', value: '2' },
];
const EXEC_LABELS: Record<string, string> = {
  '0': '未开始',
  '1': '进行中',
  '2': '已完成',
};
const EXEC_TONES: Record<string, 'blue' | 'green' | 'orange'> = {
  '0': 'blue',
  '1': 'green',
  '2': 'orange',
};
const CHANGE_OPTIONS = [
  { label: '无待确认变更', value: '0' },
  { label: '待确认目标变更', value: '1' },
];
const PLAN_STATUS_LABELS: Record<string, string> = {
  '3': '已生效',
  '4': '执行中',
  '5': '待复评',
};
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:trainPlan:add'));
const canEdit = computed(() => hasPerm('focus:trainPlan:edit'));
const canDisable = computed(() => hasPerm('focus:trainPlan:disable'));
const canResolve = computed(() => hasPerm('focus:trainPlan:resolve'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();

const children = ref<FocusChild[]>([]);
const users = ref<{ label: string; value: number | string }[]>([]);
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

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '计划项编号 / 活动 / 场所' },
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
        options: STATUS_OPTIONS,
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: EXEC_OPTIONS,
        placeholder: '全部',
      },
      fieldName: 'execStatus',
      label: '执行状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: CHANGE_OPTIONS,
        placeholder: '全部',
      },
      fieldName: 'changeFlag',
      label: '目标变更',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: users.value,
        optionFilterProp: 'label',
        placeholder: '全部实施人',
        showSearch: true,
      },
      fieldName: 'implementerId',
      label: '实施人',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'planItemNo',
      slots: { default: 'planItemNo' },
      title: '计划项编号',
      width: 155,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童 / 计划',
      width: 190,
    },
    {
      field: 'goalDesc',
      slots: { default: 'goal' },
      title: '目标 / 活动',
      minWidth: 230,
    },
    {
      field: 'levelName',
      slots: { default: 'level' },
      title: '关卡',
      width: 160,
    },
    {
      field: 'weeklyTimes',
      slots: { default: 'arrange' },
      title: '安排',
      width: 150,
    },
    {
      field: 'startDate',
      slots: { default: 'period' },
      title: '训练周期',
      width: 200,
    },
    {
      field: 'execStatus',
      slots: { default: 'execStatus' },
      title: '执行状态',
      width: 100,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 120,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 200,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusTrainingPlanListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadBaseOptions() {
  const [childRes, optionRes] = await Promise.all([
    getFocusChildListApi({ currentPage: 1, pageSize: 200 }, {}).catch(() => ({
      items: [],
      total: 0,
    })),
    getFocusChildOptionsApi().catch(() => ({ depts: [], users: [] })),
  ]);
  children.value = childRes.items;
  users.value = (optionRes.users ?? []).map((u: any) => ({
    label: `${u.nickName || u.userName || '用户'}${u.userName ? `（${u.userName}）` : ''}`,
    value: String(u.userId),
  }));
}

/* ===== 新增 / 编辑 ===== */
interface PlanItemFormState {
  activityDesc: string;
  childId?: string;
  cycleEnd?: string;
  cycleStart?: string;
  endDate?: string;
  goalId?: number | string;
  id?: number | string;
  implementerId?: string;
  levelId?: string;
  minutes: number;
  place: string;
  planId?: string;
  remark: string;
  startDate?: string;
  weeklyTimes: number;
}

const modalOpen = ref(false);
const submitting = ref(false);
const modalMode = ref<'add' | 'edit'>('add');
const form = reactive<PlanItemFormState>({
  activityDesc: '',
  childId: undefined,
  cycleEnd: undefined,
  cycleStart: undefined,
  endDate: undefined,
  goalId: undefined,
  id: undefined,
  implementerId: undefined,
  levelId: undefined,
  minutes: 15,
  place: '',
  planId: undefined,
  remark: '',
  startDate: undefined,
  weeklyTimes: 2,
});

const levelOptions = ref<{ label: string; value: string }[]>([]);
const planOptions = ref<FocusPlan[]>([]);
const planDetail = ref<FocusPlanDetail | undefined>(undefined);
const planLoading = ref(false);

const editablePlanOptions = computed(() =>
  planOptions.value.map((plan) => ({
    label: `${plan.planNo || '计划'} v${plan.versionNo ?? 1} · ${PLAN_STATUS_LABELS[plan.status ?? ''] || plan.status || '-'} · ${plan.cycleStart || '-'} ~ ${plan.cycleEnd || '-'}`,
    value: String(plan.id),
  })),
);

const shortGoalOptions = computed(() => {
  const goals = (planDetail.value?.goals ?? []).filter(
    (g) => g.goalType === '2' && g.status !== '6',
  );
  return [
    { label: '非目标活动（仅管理员，需填写活动说明）', value: '0' },
    ...goals.map((g) => ({
      label: `${g.goalNo || '目标'} · ${g.goalDesc || ''}`,
      value: String(g.id),
    })),
  ];
});

function periodText(row: FocusTrainingPlanItem) {
  return `${row.startDate || '-'} ~ ${row.endDate || '-'}`;
}

function todayStr() {
  const d = new Date();
  const m = `${d.getMonth() + 1}`.padStart(2, '0');
  const day = `${d.getDate()}`.padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
}

function clampDate(date: string, start?: string, end?: string) {
  let result = date;
  if (start && result < start) {
    result = start;
  }
  if (end && result > end) {
    result = end;
  }
  return result;
}

async function loadChildPlans(childId?: string) {
  planOptions.value = [];
  if (!childId) {
    return;
  }
  planLoading.value = true;
  try {
    const res = await getFocusPlanListApi(
      { currentPage: 1, pageSize: 100 },
      { childId, isCurrent: '1' },
    );
    planOptions.value = (res.items ?? []).filter(
      (p) => p.status === '3' || p.status === '4',
    );
  } finally {
    planLoading.value = false;
  }
}

async function loadPlanDetail(planId?: string) {
  planDetail.value = undefined;
  if (!planId) {
    return;
  }
  planLoading.value = true;
  try {
    planDetail.value = await getFocusPlanDetailApi(planId);
  } catch {
    message.warning('计划详情加载失败');
  } finally {
    planLoading.value = false;
  }
}

async function onChildChange() {
  form.planId = undefined;
  planDetail.value = undefined;
  form.goalId = undefined;
  form.cycleStart = undefined;
  form.cycleEnd = undefined;
  await loadChildPlans(form.childId);
}

async function onPlanChange() {
  form.goalId = undefined;
  await loadPlanDetail(form.planId);
  const detail = planDetail.value;
  form.cycleStart = detail?.cycleStart;
  form.cycleEnd = detail?.cycleEnd;
  if (detail) {
    const base = todayStr();
    form.startDate = clampDate(base, detail.cycleStart, detail.cycleEnd);
    form.endDate = detail.cycleEnd || base;
  }
}

async function refreshLevels(
  currentLevelId?: string,
  currentLevelName?: string,
) {
  try {
    const list = await getFocusLevelListApi({ status: '1' });
    const options = list.map((level) => ({
      label: `${level.levelCode} · ${level.levelName}`,
      value: String(level.id),
    }));
    if (
      currentLevelId &&
      !options.some((o) => o.value === String(currentLevelId))
    ) {
      options.unshift({
        label: `${currentLevelName || '当前关卡'}（已下架，仅保留原选择）`,
        value: String(currentLevelId),
      });
    }
    levelOptions.value = options;
  } catch {
    levelOptions.value = [];
  }
}

async function openAdd() {
  if (!canAdd.value) {
    return;
  }
  modalMode.value = 'add';
  form.id = undefined;
  form.childId = undefined;
  form.planId = undefined;
  form.goalId = undefined;
  form.activityDesc = '';
  form.levelId = undefined;
  form.weeklyTimes = 2;
  form.minutes = 15;
  form.implementerId = undefined;
  form.place = '';
  form.startDate = undefined;
  form.endDate = undefined;
  form.remark = '';
  form.cycleStart = undefined;
  form.cycleEnd = undefined;
  planOptions.value = [];
  planDetail.value = undefined;
  await refreshLevels();
  modalOpen.value = true;
}

async function openEdit(row: FocusTrainingPlanItem) {
  if (!canEdit.value) {
    return;
  }
  modalMode.value = 'edit';
  form.id = row.id;
  form.childId =
    row.childId === null || row.childId === undefined
      ? undefined
      : String(row.childId);
  form.planId =
    row.planId === null || row.planId === undefined
      ? undefined
      : String(row.planId);
  form.goalId = String(row.goalId ?? '0');
  form.activityDesc = row.activityDesc ?? '';
  form.levelId =
    row.levelId === null || row.levelId === undefined
      ? undefined
      : String(row.levelId);
  form.weeklyTimes = row.weeklyTimes ?? 2;
  form.minutes = row.minutes ?? 15;
  form.implementerId =
    row.implementerId === null || row.implementerId === undefined
      ? undefined
      : String(row.implementerId);
  form.place = row.place ?? '';
  form.startDate = row.startDate;
  form.endDate = row.endDate;
  form.remark = row.remark ?? '';
  form.cycleStart = undefined;
  form.cycleEnd = undefined;
  await Promise.all([
    refreshLevels(form.levelId, row.levelName ?? row.levelCode),
    (async () => {
      planOptions.value = row.planId
        ? ([
            {
              cycleEnd: undefined,
              cycleStart: undefined,
              id: row.planId,
              planNo: row.planNo,
              status: '3',
              versionNo: row.planVersion,
            },
          ] as FocusPlan[])
        : [];
      await loadPlanDetail(form.planId);
      const detail = planDetail.value;
      if (detail) {
        form.cycleStart = detail.cycleStart;
        form.cycleEnd = detail.cycleEnd;
      }
    })(),
  ]);
  modalOpen.value = true;
}

function validateForm(): string | undefined {
  if (!form.childId) {
    return '请选择儿童';
  }
  if (!form.planId) {
    return '请选择当前生效或执行中的计划';
  }
  if (form.goalId === undefined || String(form.goalId).trim() === '') {
    return '请选择短期目标或非目标活动';
  }
  if (
    String(form.goalId) === '0' &&
    modalMode.value === 'add' &&
    !form.activityDesc.trim()
  ) {
    return '非目标活动必须填写活动说明';
  }
  if (String(form.goalId) === '0' && form.activityDesc.length > 200) {
    return '活动说明不超过 200 个字符';
  }
  if (!form.levelId) {
    return '请选择训练关卡';
  }
  if (
    !Number.isInteger(form.weeklyTimes) ||
    form.weeklyTimes < 1 ||
    form.weeklyTimes > 14
  ) {
    return '每周次数需为 1 ~ 14 的整数';
  }
  if (
    !Number.isInteger(form.minutes) ||
    form.minutes < 1 ||
    form.minutes > 30
  ) {
    return '单次时长需为 1 ~ 30 分钟的整数';
  }
  if (!form.startDate || !form.endDate) {
    return '请选择训练开始与结束日期';
  }
  if (form.startDate > form.endDate) {
    return '训练开始日期不能晚于结束日期';
  }
  if (form.cycleStart && form.startDate < form.cycleStart) {
    return `训练开始日期不能早于计划周期开始日期（${form.cycleStart}）`;
  }
  if (form.cycleEnd && form.endDate > form.cycleEnd) {
    return `训练结束日期不能晚于计划周期结束日期（${form.cycleEnd}）`;
  }
  if (form.place.length > 50) {
    return '训练场所不超过 50 个字符';
  }
  if (form.remark.length > 200) {
    return '备注不超过 200 个字符';
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const goalIdNum = Number(form.goalId);
  const payload: FocusTrainingPlanForm = {
    activityDesc: goalIdNum === 0 ? form.activityDesc.trim() : undefined,
    endDate: form.endDate ?? '',
    goalId: goalIdNum,
    implementerId: form.implementerId || undefined,
    levelId: form.levelId,
    minutes: form.minutes,
    place: form.place.trim() || undefined,
    planId: form.planId,
    remark: form.remark.trim() || undefined,
    startDate: form.startDate ?? '',
    weeklyTimes: form.weeklyTimes,
  };
  if (form.id) {
    payload.id = form.id;
  }
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusTrainingPlanApi(payload);
      message.success('训练计划项已修改');
    } else {
      await addFocusTrainingPlanApi(payload);
      message.success('训练计划项已新增');
    }
    modalOpen.value = false;
    reloadTable();
  } finally {
    submitting.value = false;
  }
}

function confirmDisable(row: FocusTrainingPlanItem) {
  if (!canDisable.value) {
    return;
  }
  Modal.confirm({
    content: `停用后该计划项不再参与排课与执行，历史记录保留。确定停用「${row.planItemNo}」吗？`,
    okButtonProps: { danger: true },
    okText: '确认停用',
    title: '停用训练计划项',
    async onOk() {
      await disableFocusTrainingPlanApi(row.id);
      message.success('训练计划项已停用');
      reloadTable();
    },
  });
}

/* ===== 目标变更确认 ===== */
const resolveOpen = ref(false);
const resolveSubmitting = ref(false);
const resolveTarget = ref<FocusTrainingPlanItem | undefined>(undefined);
const resolveGoals = ref<{ label: string; value: string }[]>([]);
const resolveForm = reactive<{
  action: string;
  endDate?: string;
  implementerId?: string;
  levelId?: string;
  minutes?: number;
  newGoalId?: string;
  place?: string;
  startDate?: string;
  weeklyTimes?: number;
}>({
  action: 'keep',
});

async function openResolve(row: FocusTrainingPlanItem) {
  if (!canResolve.value) {
    return;
  }
  resolveTarget.value = row;
  resolveForm.action = 'keep';
  resolveForm.newGoalId = undefined;
  resolveForm.levelId =
    row.levelId === null || row.levelId === undefined
      ? undefined
      : String(row.levelId);
  resolveForm.weeklyTimes = row.weeklyTimes;
  resolveForm.minutes = row.minutes;
  resolveForm.implementerId =
    row.implementerId === null || row.implementerId === undefined
      ? undefined
      : String(row.implementerId);
  resolveForm.place = row.place ?? '';
  resolveForm.startDate = row.startDate;
  resolveForm.endDate = row.endDate;
  resolveGoals.value = [];
  await refreshLevels(
    row.levelId === null || row.levelId === undefined
      ? undefined
      : String(row.levelId),
    row.levelName ?? row.levelCode,
  );
  try {
    const res = await getFocusPlanListApi(
      { currentPage: 1, pageSize: 100 },
      { childId: row.childId, isCurrent: '1' },
    );
    const newPlan =
      (res.items ?? []).find(
        (p) =>
          String(p.parentPlanId ?? '') === String(row.planId ?? '') &&
          ['3', '4', '5'].includes(p.status ?? ''),
      ) ??
      (res.items ?? []).find((p) => ['3', '4', '5'].includes(p.status ?? ''));
    if (newPlan) {
      const detail = await getFocusPlanDetailApi(newPlan.id);
      resolveGoals.value = (detail.goals ?? [])
        .filter((g) => g.goalType === '2' && g.status !== '6')
        .map((g) => ({
          label: `${g.goalNo || '目标'} · ${g.goalDesc || ''}`,
          value: String(g.id),
        }));
    }
  } catch {
    resolveGoals.value = [];
  }
  resolveOpen.value = true;
}

async function submitResolve() {
  if (!resolveTarget.value) {
    return;
  }
  if (resolveForm.action === 'replace' && !resolveForm.newGoalId) {
    message.warning('替换目标时请指定新目标');
    return;
  }
  const payload: FocusTrainingPlanResolveForm = {
    action: resolveForm.action,
  };
  if (resolveForm.newGoalId) {
    payload.newGoalId = resolveForm.newGoalId;
  }
  if (resolveForm.action !== 'void') {
    if (resolveForm.levelId) {
      payload.levelId = resolveForm.levelId;
    }
    if (resolveForm.weeklyTimes !== undefined) {
      payload.weeklyTimes = resolveForm.weeklyTimes;
    }
    if (resolveForm.minutes !== undefined) {
      payload.minutes = resolveForm.minutes;
    }
    if (resolveForm.implementerId) {
      payload.implementerId = resolveForm.implementerId;
    }
    if (resolveForm.place !== undefined) {
      payload.place = resolveForm.place.trim();
    }
    if (resolveForm.startDate) {
      payload.startDate = resolveForm.startDate;
    }
    if (resolveForm.endDate) {
      payload.endDate = resolveForm.endDate;
    }
  }
  resolveSubmitting.value = true;
  try {
    await resolveFocusTrainingPlanChangeApi(resolveTarget.value.id, payload);
    message.success('目标变更已确认');
    resolveOpen.value = false;
    reloadTable();
  } finally {
    resolveSubmitting.value = false;
  }
}

onMounted(async () => {
  await loadBaseOptions();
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
        新增训练计划项
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="计划生效修订后，原生效项自动标记待确认"
        tone="purple"
      />
    </template>

    <template #planItemNo="{ row }">
      <span class="tp-code">{{ row.planItemNo || '-' }}</span>
    </template>
    <template #child="{ row }">
      <div class="tp-cell">
        <span class="tp-cell__title">{{ row.childName || '-' }}</span>
        <span class="tp-cell__sub">
          {{ row.planNo || '-' }} · v{{ row.planVersion ?? 1 }}
        </span>
      </div>
    </template>
    <template #goal="{ row }">
      <div class="tp-cell">
        <span class="tp-cell__title">
          {{
            row.goalId && Number(row.goalId) > 0
              ? row.goalDesc || '目标'
              : row.activityDesc || '非目标活动'
          }}
        </span>
        <span class="tp-cell__sub">
          {{ row.goalId && Number(row.goalId) > 0 ? '短期目标' : '非目标活动' }}
        </span>
      </div>
    </template>
    <template #level="{ row }">
      <div class="tp-cell">
        <span class="tp-cell__title">{{ row.levelName || '-' }}</span>
        <span class="tp-cell__sub">{{ row.levelCode || '' }}</span>
      </div>
    </template>
    <template #arrange="{ row }">
      <div class="tp-cell">
        <span class="tp-cell__title">
          每周 {{ row.weeklyTimes ?? '-' }} 次 · {{ row.minutes ?? '-' }} 分钟
        </span>
        <span class="tp-cell__sub">
          {{ row.implementerName || '未指定实施人' }} ·
          {{ row.place || '未指定场所' }}
        </span>
      </div>
    </template>
    <template #period="{ row }">
      <span class="tp-period">{{ periodText(row) }}</span>
    </template>
    <template #execStatus="{ row }">
      <BaseStatusTag
        :text="EXEC_LABELS[row.execStatus ?? '0'] || row.execStatus || '-'"
        :tone="EXEC_TONES[row.execStatus ?? '0'] ?? 'blue'"
      />
    </template>
    <template #status="{ row }">
      <div class="tp-status">
        <BaseStatusTag
          :text="STATUS_LABELS[row.status ?? ''] || row.status || '-'"
          :tone="
            row.status === '1' ? 'green' : row.status === '2' ? 'orange' : 'red'
          "
        />
        <BaseStatusTag
          v-if="row.status === '1' && row.changeFlag === '1'"
          text="需确认"
          tone="red"
        />
      </div>
    </template>
    <template #action="{ row }">
      <Button
        v-if="canEdit && row.status === '1' && row.changeFlag === '0'"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canResolve && row.status === '1' && row.changeFlag === '1'"
        size="small"
        type="link"
        @click="openResolve(row)"
      >
        确认目标变更
      </Button>
      <Button
        v-if="canDisable && row.status === '1' && row.changeFlag === '0'"
        danger
        size="small"
        type="link"
        @click="confirmDisable(row)"
      >
        停用
      </Button>
      <span
        v-if="
          row.status !== '1' ||
          (row.changeFlag === '1' && !canResolve) ||
          (row.changeFlag === '0' && !canEdit && !canDisable)
        "
      >
        —
      </span>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="submitting"
    :ok-text="modalMode === 'edit' ? '保存修改' : '确认新增'"
    :title="modalMode === 'edit' ? '编辑训练计划项' : '新增训练计划项'"
    width="800px"
    @ok="submitForm"
  >
    <Alert
      class="mb-3"
      message="仅当前生效 / 执行中的计划可维护；训练日期须落在计划周期内；仅上架关卡可选；非目标活动仅管理员可创建且必须填写活动说明。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="form.childId"
            :disabled="modalMode === 'edit'"
            :loading="planLoading"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童"
            show-search
            @change="onChildChange"
          />
        </FormItem>
        <FormItem
          class="base-col-span-2"
          label="所属计划（生效 / 执行中）"
          required
        >
          <Select
            v-model:value="form.planId"
            :disabled="modalMode === 'edit'"
            :loading="planLoading"
            :options="editablePlanOptions"
            option-filter-prop="label"
            placeholder="请先选择儿童"
            show-search
            @change="onPlanChange"
          />
        </FormItem>
      </div>
      <FormItem label="关联短期目标 / 非目标活动" required>
        <Select
          v-model:value="form.goalId"
          :loading="planLoading"
          :options="shortGoalOptions"
          option-filter-prop="label"
          placeholder="请选择短期目标"
          show-search
        />
      </FormItem>
      <FormItem v-if="String(form.goalId) === '0'" label="活动说明" required>
        <Textarea
          v-model:value="form.activityDesc"
          :maxlength="200"
          placeholder="如：自由游戏与放松（非目标类活动）"
          :rows="2"
          show-count
        />
      </FormItem>
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="训练关卡（仅上架）" required>
          <Select
            v-model:value="form.levelId"
            :options="levelOptions"
            option-filter-prop="label"
            placeholder="请选择关卡"
            show-search
          />
        </FormItem>
        <FormItem label="每周次数" required>
          <InputNumber
            v-model:value="form.weeklyTimes"
            class="w-full"
            :max="14"
            :min="1"
          />
        </FormItem>
        <FormItem label="单次时长（分钟）" required>
          <InputNumber
            v-model:value="form.minutes"
            class="w-full"
            :max="30"
            :min="1"
          />
        </FormItem>
      </div>
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="实施人">
          <Select
            v-model:value="form.implementerId"
            allow-clear
            :options="users"
            option-filter-prop="label"
            placeholder="可选"
            show-search
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="训练场所">
          <Input
            v-model:value="form.place"
            :maxlength="50"
            placeholder="如 感统训练室"
          />
        </FormItem>
      </div>
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="训练开始日期" required>
          <DatePicker
            v-model:value="form.startDate"
            class="w-full"
            placeholder="开始日期"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="训练结束日期" required>
          <DatePicker
            v-model:value="form.endDate"
            class="w-full"
            placeholder="结束日期"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
      </div>
      <FormItem label="备注">
        <Input
          v-model:value="form.remark"
          :maxlength="200"
          placeholder="可选"
        />
      </FormItem>
      <div v-if="form.cycleStart || form.cycleEnd" class="tp-cycle-tip">
        计划周期：{{ form.cycleStart || '-' }} ~
        {{ form.cycleEnd || '-' }}，训练日期须落在周期内。
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="resolveOpen"
    :confirm-loading="resolveSubmitting"
    ok-text="确认处理"
    title="目标变更确认"
    width="720px"
    @ok="submitResolve"
  >
    <Alert
      class="mb-3"
      message="计划修订生效后，原生效训练项需逐条确认：保留并匹配新版本短期目标 / 替换为新目标 / 作废。处理后可继续调整关卡与安排。"
      show-icon
      type="warning"
    />
    <Form layout="vertical">
      <div class="tp-resolve-summary">
        <div>
          <span class="tp-cell__sub">计划项</span>
          <div>{{ resolveTarget?.planItemNo }}</div>
        </div>
        <div>
          <span class="tp-cell__sub">儿童</span>
          <div>{{ resolveTarget?.childName }}</div>
        </div>
        <div>
          <span class="tp-cell__sub">原目标</span>
          <div>{{ resolveTarget?.goalDesc || '—' }}</div>
        </div>
      </div>
      <FormItem label="处理方式" required>
        <Select
          v-model:value="resolveForm.action"
          :options="[
            { label: '保留并匹配新版本目标（keep）', value: 'keep' },
            { label: '替换为新目标（replace）', value: 'replace' },
            { label: '作废该项（void）', value: 'void' },
          ]"
        />
      </FormItem>
      <FormItem
        v-if="resolveForm.action !== 'void'"
        :label="
          resolveForm.action === 'replace'
            ? '新目标（必选）'
            : '新目标（可选，留空按同编号 / 同描述自动匹配）'
        "
        :required="resolveForm.action === 'replace'"
      >
        <Select
          v-model:value="resolveForm.newGoalId"
          allow-clear
          :options="resolveGoals"
          option-filter-prop="label"
          placeholder="选择新版本计划中的短期目标"
          show-search
        />
      </FormItem>
      <template v-if="resolveForm.action !== 'void'">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="关卡">
            <Select
              v-model:value="resolveForm.levelId"
              :options="levelOptions"
              option-filter-prop="label"
              show-search
            />
          </FormItem>
          <FormItem label="每周次数">
            <InputNumber
              v-model:value="resolveForm.weeklyTimes"
              class="w-full"
              :max="14"
              :min="1"
            />
          </FormItem>
          <FormItem label="时长（分钟）">
            <InputNumber
              v-model:value="resolveForm.minutes"
              class="w-full"
              :max="30"
              :min="1"
            />
          </FormItem>
        </div>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="实施人">
            <Select
              v-model:value="resolveForm.implementerId"
              allow-clear
              :options="users"
              option-filter-prop="label"
              show-search
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="训练场所">
            <Input v-model:value="resolveForm.place" :maxlength="50" />
          </FormItem>
        </div>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="开始日期">
            <DatePicker
              v-model:value="resolveForm.startDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="结束日期">
            <DatePicker
              v-model:value="resolveForm.endDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
        </div>
      </template>
    </Form>
  </Modal>
</template>

<style scoped>
.tp-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
}

.tp-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.tp-cell__title {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13px;
  color: var(--base-ink);
  white-space: nowrap;
}

.tp-cell__sub {
  font-size: 12px;
  color: var(--base-muted);
}

.tp-period {
  font-size: 12px;
  white-space: nowrap;
}

.tp-status {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.tp-cycle-tip {
  padding: 8px 12px;
  font-size: 12px;
  color: var(--base-muted);
  background: var(--base-neutral-50);
  border-radius: var(--base-radius-sm);
}

.tp-resolve-summary {
  display: grid;
  grid-template-columns: 120px 120px 1fr;
  gap: 12px;
  padding: 10px 12px;
  margin-bottom: 12px;
  font-size: 13px;
  background: var(--base-neutral-50);
  border-radius: var(--base-radius-sm);
}
</style>
