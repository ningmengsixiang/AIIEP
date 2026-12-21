<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusAssessment,
  FocusAssessmentStartForm,
} from '#/api/focus/assessment';
import type { FocusChild, FocusChildUserOption } from '#/api/focus/child';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Form,
  FormItem,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  getFocusAssessmentListApi,
  startFocusAssessmentApi,
} from '#/api/focus/assessment';
import {
  getFocusChildListApi,
  getFocusChildOptionsApi,
} from '#/api/focus/child';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusAssessmentList' });

const ASSESS_TYPE_FALLBACK = [
  { label: '基线评估', value: '1' },
  { label: '阶段评估', value: '2' },
  { label: '复评', value: '3' },
];
const ASSESS_TYPE_LABELS: Record<string, string> = {
  '1': '基线评估',
  '2': '阶段评估',
  '3': '复评',
};
const ASSESS_STATUS_FALLBACK = [
  { label: '待开始', value: '0' },
  { label: '进行中', value: '1' },
  { label: '待复核', value: '2' },
  { label: '已完成', value: '3' },
  { label: '已作废', value: '4' },
];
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
const DATA_SOURCE_OPTIONS = [
  { label: '设备采集', value: '1' },
  { label: '专业观察', value: '2' },
  { label: '模拟数据', value: '3' },
];
const DATA_SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '专业观察',
  '3': '模拟数据',
};

const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canStart = computed(() => hasPerm('focus:assessment:start'));
const canCompare = computed(() => hasPerm('focus:assessment:compare'));

const assessTypeDict = ref<DictDataItem[]>([]);
const assessStatusDict = ref<DictDataItem[]>([]);
const assessTypeOptions = computed(() =>
  assessTypeDict.value.length > 0
    ? toOptions(assessTypeDict.value)
    : ASSESS_TYPE_FALLBACK,
);
const assessStatusOptions = computed(() =>
  assessStatusDict.value.length > 0
    ? toOptions(assessStatusDict.value)
    : ASSESS_STATUS_FALLBACK,
);

function typeText(value?: string) {
  return (
    dictLabel(assessTypeDict.value, value) ||
    ASSESS_TYPE_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function statusText(value?: string) {
  return (
    dictLabel(assessStatusDict.value, value) ||
    ASSESS_STATUS_LABELS[value ?? ''] ||
    value ||
    '-'
  );
}
function dataSourceText(value?: string) {
  return DATA_SOURCE_LABELS[value ?? ''] ?? value ?? '-';
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入评估编号' },
      fieldName: 'assessmentNo',
      label: '评估编号',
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
        options: assessTypeOptions.value,
        placeholder: '全部',
      },
      fieldName: 'assessType',
      label: '评估类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: assessStatusOptions.value,
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'assessmentNo',
      slots: { default: 'assessmentNo' },
      title: '评估编号',
      width: 150,
    },
    { field: 'childName', title: '儿童姓名', width: 110 },
    { field: 'assessType', title: '评估类型', width: 100 },
    { field: 'assessDate', title: '评估日期', width: 110 },
    { field: 'assessorName', title: '评估人', width: 110 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    {
      field: 'totalScore',
      slots: { default: 'totalScore' },
      title: '总分',
      width: 90,
    },
    {
      field: 'thresholdVersionName',
      slots: { default: 'threshold' },
      title: '阈值版本',
      minWidth: 160,
    },
    { field: 'submitTime', title: '提交时间', width: 150 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 150,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusAssessmentListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadDicts() {
  const [typeDict, statusDict] = await Promise.all([
    getDictsApi('focus_assess_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_assess_status').catch((): DictDataItem[] => []),
  ]);
  assessTypeDict.value = typeDict;
  assessStatusDict.value = statusDict;
}

const refreshKey = ref(0);
const children = ref<FocusChild[]>([]);
const users = ref<FocusChildUserOption[]>([]);
const childSelectOptions = computed(() =>
  children.value
    .filter((c) => c.status === '1')
    .map((c) => ({
      label: `${c.childNo || c.id} ${c.name || ''}`,
      value: c.id,
    })),
);
const userSelectOptions = computed(() =>
  users.value.map((u) => ({
    label: `${u.nickName || u.userName}（${u.userName}）`,
    value: u.userId,
  })),
);

function localToday() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

async function loadStartOptions() {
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

function goDetail(row: FocusAssessment) {
  router.push({
    path: '/focus/assessment/detail',
    query: { id: String(row.id) },
  });
}

function goCompare(row: FocusAssessment) {
  router.push({
    path: '/focus/assessment/compare',
    query: { baseId: String(row.id), childId: String(row.childId ?? '') },
  });
}

/* ===== 发起评估 ===== */
const startOpen = ref(false);
const startSaving = ref(false);
const startOptionsLoaded = ref(false);
const startForm = reactive<{
  assessDate: string;
  assessorId?: number | string;
  assessType: string;
  childId?: number | string;
  dataSource: string;
  remark: string;
}>({
  assessDate: '',
  assessorId: undefined,
  assessType: '1',
  childId: undefined,
  dataSource: '2',
  remark: '',
});

async function openStart() {
  startForm.assessDate = localToday();
  startForm.assessorId = undefined;
  startForm.assessType = '1';
  startForm.childId = undefined;
  startForm.dataSource = '2';
  startForm.remark = '';
  startOpen.value = true;
  if (!startOptionsLoaded.value) {
    await loadStartOptions();
    startOptionsLoaded.value = true;
  }
}

async function submitStart() {
  if (!startForm.childId) {
    message.warning('请选择在训儿童');
    return;
  }
  if (!startForm.assessType) {
    message.warning('请选择评估类型');
    return;
  }
  if (!startForm.assessDate) {
    message.warning('请选择评估日期');
    return;
  }
  if (!startForm.assessorId) {
    message.warning('请选择评估人');
    return;
  }
  const payload: FocusAssessmentStartForm = {
    assessDate: startForm.assessDate,
    assessorId: startForm.assessorId,
    assessType: startForm.assessType,
    childId: startForm.childId,
    dataSource: startForm.dataSource,
    remark: startForm.remark.trim() || undefined,
  };
  startSaving.value = true;
  try {
    const id = await startFocusAssessmentApi(payload);
    message.success('评估已发起，请录入表现项');
    startOpen.value = false;
    refreshKey.value++;
    if (id) {
      router.push({
        path: '/focus/assessment/detail',
        query: { id: String(id) },
      });
    }
  } finally {
    startSaving.value = false;
  }
}

onMounted(async () => {
  await loadDicts();
});
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canStart" type="primary" @click="openStart">
        发起评估
      </Button>
    </template>

    <template #assessmentNo="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        {{ row.assessmentNo }}
      </Button>
    </template>
    <template #assessType="{ row }">
      {{ typeText(row.assessType) }}
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="ASSESS_STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #totalScore="{ row }">
      {{ row.totalScore ?? '-' }}
    </template>
    <template #threshold="{ row }">
      <span v-if="row.thresholdVersionName || row.thresholdVersionCode">
        {{ row.thresholdVersionName || row.thresholdVersionCode }}
      </span>
      <span v-else>-</span>
      <BaseStatusTag
        v-if="row.thresholdVersionId"
        class="ml-1"
        :text="row.thresholdCalibrated === '1' ? '已校准' : '未校准'"
        :tone="row.thresholdCalibrated === '1' ? 'green' : 'amber'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">详情</Button>
      <Button
        v-if="canCompare && row.status === '3'"
        size="small"
        type="link"
        @click="goCompare(row)"
      >
        复评对比
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="startOpen"
    :confirm-loading="startSaving"
    :width="560"
    title="发起评估"
    @ok="submitStart"
  >
    <Form :label-col="{ span: 5 }" layout="horizontal">
      <FormItem label="在训儿童" required>
        <Select
          v-model:value="startForm.childId"
          :options="childSelectOptions"
          option-filter-prop="label"
          placeholder="请选择在训儿童（需已签知情同意）"
          show-search
        />
      </FormItem>
      <FormItem label="评估类型" required>
        <Select
          v-model:value="startForm.assessType"
          :options="assessTypeOptions"
          placeholder="请选择评估类型"
        />
      </FormItem>
      <FormItem label="评估日期" required>
        <DatePicker
          v-model:value="startForm.assessDate"
          class="w-full"
          value-format="YYYY-MM-DD"
        />
      </FormItem>
      <FormItem label="评估人" required>
        <Select
          v-model:value="startForm.assessorId"
          :options="userSelectOptions"
          option-filter-prop="label"
          placeholder="请选择评估人"
          show-search
        />
      </FormItem>
      <FormItem label="数据来源">
        <Select
          v-model:value="startForm.dataSource"
          :options="DATA_SOURCE_OPTIONS"
        />
      </FormItem>
      <FormItem label="备注">
        <Textarea
          v-model:value="startForm.remark"
          :maxlength="500"
          :rows="2"
          placeholder="可选，评估背景说明"
        />
      </FormItem>
    </Form>
    <div class="assess-start-hint">
      同一儿童同一评估类型仅允许存在一条进行中 / 待复核评估；当前数据来源：{{
        dataSourceText(startForm.dataSource)
      }}。
    </div>
  </Modal>
</template>

<style scoped>
.assess-start-hint {
  padding: var(--base-space-2) var(--base-space-3);
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-muted);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}
</style>
