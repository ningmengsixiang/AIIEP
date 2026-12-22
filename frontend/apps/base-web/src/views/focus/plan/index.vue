<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusPlan } from '#/api/focus/plan';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import { getFocusPlanListApi } from '#/api/focus/plan';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusPlanList' });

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
const PLAN_STATUS_FALLBACK = [
  { label: '草稿', value: '0' },
  { label: '待审议', value: '1' },
  { label: '待签字', value: '2' },
  { label: '已生效', value: '3' },
  { label: '执行中', value: '4' },
  { label: '待复评', value: '5' },
  { label: '已结案', value: '6' },
  { label: '已修订', value: '7' },
];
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
const DUE_SOON_OPTIONS = [
  { label: '14 天内到期', value: '14' },
  { label: '7 天内到期', value: '7' },
];

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:plan:add'));
const canEdit = computed(() => hasPerm('focus:plan:edit'));

function queryText(key: string) {
  const value = route.query[key];
  return typeof value === 'string' && value.length > 0 ? value : undefined;
}

const planTypeDict = ref<DictDataItem[]>([]);
const planStatusDict = ref<DictDataItem[]>([]);
const planTypeOptions = computed(() =>
  planTypeDict.value.length > 0
    ? toOptions(planTypeDict.value)
    : PLAN_TYPE_FALLBACK,
);
const planStatusOptions = computed(() =>
  planStatusDict.value.length > 0
    ? toOptions(planStatusDict.value)
    : PLAN_STATUS_FALLBACK,
);

function typeText(value?: string) {
  return (
    dictLabel(planTypeDict.value, value) ||
    PLAN_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function statusText(value?: string) {
  return (
    dictLabel(planStatusDict.value, value) ||
    PLAN_STATUS_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入计划编号' },
      fieldName: 'planNo',
      label: '计划编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童姓名' },
      fieldName: 'childName',
      label: '儿童姓名',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: planTypeOptions.value,
        placeholder: '全部',
      },
      fieldName: 'planType',
      label: '计划类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: planStatusOptions.value,
        placeholder: '全部',
      },
      defaultValue: queryText('status'),
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: DUE_SOON_OPTIONS,
        placeholder: '全部',
      },
      defaultValue: queryText('dueSoon'),
      fieldName: 'dueSoon',
      label: '到期提醒',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'planNo', slots: { default: 'planNo' }, title: '计划编号', width: 108 },
    { field: 'childName', slots: { default: 'child' }, title: '儿童', width: 98 },
    { field: 'planType', slots: { default: 'planType' }, title: '类型', width: 62 },
    { field: 'versionNo', slots: { default: 'version' }, title: '版本', width: 74 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 80 },
    { field: 'cycleStart', slots: { default: 'cycle' }, title: '计划周期', width: 185 },
    { field: 'sourceAssessmentNo', title: '评估依据', minWidth: 80 },
    { field: 'goalCount', slots: { default: 'goals' }, title: '目标 / 服务', width: 100 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 130 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusPlanListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadDicts() {
  const [typeDict, statusDict] = await Promise.all([
    getDictsApi('focus_plan_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_plan_status').catch((): DictDataItem[] => []),
  ]);
  planTypeDict.value = typeDict;
  planStatusDict.value = statusDict;
}

function goDetail(row: FocusPlan) {
  router.push({
    path: '/focus/plan/detail',
    query: { id: String(row.id) },
  });
}

function goEdit(row: FocusPlan) {
  router.push({
    path: '/focus/plan/edit',
    query: { id: String(row.id) },
  });
}

function goCreate() {
  router.push({ path: '/focus/plan/edit' });
}

onMounted(async () => {
  await loadDicts();
});
</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="goCreate"> 新建计划 </Button>
    </template>

    <template #planNo="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        {{ row.planNo }}
      </Button>
    </template>
    <template #child="{ row }">
      <div class="plan-child">
        <span class="plan-child__name">{{ row.childName || '-' }}</span>
        <span v-if="row.childNo" class="plan-child__no">
          {{ row.childNo }}
        </span>
      </div>
    </template>
    <template #planType="{ row }">
      {{ typeText(row.planType) }}
    </template>
    <template #version="{ row }">
      <span class="pl-version">
        <span>v{{ row.versionNo ?? 1 }}</span>
        <BaseStatusTag
          v-if="row.isCurrent !== '1'"
          text="历史"
          tone="red"
        />
      </span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="PLAN_STATUS_TONE[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #cycle="{ row }">
      <span class="pl-period">{{ row.cycleStart || '-' }} ~ {{ row.cycleEnd || '-' }}</span>
    </template>
    <template #goals="{ row }">
      <span class="pl-goals">
        <span>长{{ row.longGoalCount ?? 0 }}</span>
        <span>短{{ row.shortGoalCount ?? 0 }}</span>
        <span>服务{{ row.serviceCount ?? 0 }}</span>
      </span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">详情</Button>
      <Button
        v-if="canEdit && row.status === '0' && row.isCurrent === '1'"
        size="small"
        type="link"
        @click="goEdit(row)"
      >
        编辑
      </Button>
    </template>
  </BaseSearchTablePage>
</template>

<style scoped>
.plan-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.plan-child__name {
  font-size: 13px;
  color: var(--base-ink);
}

.plan-child__no {
  font-size: 12px;
  color: var(--base-muted);
}

.pl-period {
  font-size: 12px;
  white-space: nowrap;
}

.pl-version {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 2px 4px;
  align-items: center;
  justify-content: center;
}

.pl-goals {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 0 6px;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
}
</style>
