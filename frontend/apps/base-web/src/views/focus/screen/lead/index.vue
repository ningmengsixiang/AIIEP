<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusScreenLeadOwner,
  FocusScreenLeadStats,
} from '#/api/focus/screenLead';

import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import {
  getFocusScreenLeadListApi,
  getFocusScreenLeadOwnersApi,
  getFocusScreenLeadStatsApi,
} from '#/api/focus/screenLead';

defineOptions({ name: 'FocusScreenLeadList' });

const STATUS_OPTIONS = [
  { label: '待联系', value: '0' },
  { label: '已预约', value: '1' },
  { label: '已到店', value: '2' },
  { label: '已评估', value: '3' },
  { label: '已关闭', value: '4' },
];
const STATUS_TONE: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'teal',
  '3': 'green',
  '4': 'red',
};
const SOURCE_OPTIONS = [
  { label: '筛查转介', value: '1' },
  { label: '机构转介', value: '2' },
  { label: '手动录入', value: '3' },
  { label: '活动', value: '4' },
];
const LEVEL_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'amber',
  '3': 'red',
};

const router = useRouter();
const owners = ref<FocusScreenLeadOwner[]>([]);
const stats = ref<FocusScreenLeadStats>({});

const ownerOptions = computed(() =>
  owners.value.map((u) => ({
    label: `${u.nickName || u.userName || u.userId}`,
    value: String(u.userId),
  })),
);

const statCards = computed(() => [
  { key: 'total', label: '全部线索', tone: 'blue', value: stats.value.total ?? 0 },
  { key: 'pending', label: '待联系', tone: 'amber', value: stats.value.pending ?? 0 },
  { key: 'booked', label: '已预约', tone: 'blue', value: stats.value.booked ?? 0 },
  { key: 'arrived', label: '已到店', tone: 'teal', value: stats.value.arrived ?? 0 },
  { key: 'assessed', label: '已评估', tone: 'green', value: stats.value.assessed ?? 0 },
  { key: 'closed', label: '已关闭', tone: 'red', value: stats.value.closed ?? 0 },
]);

async function loadMeta() {
  const [ownerRes, statRes] = await Promise.all([
    getFocusScreenLeadOwnersApi().catch(() => []),
    getFocusScreenLeadStatsApi().catch(() => ({})),
  ]);
  owners.value = ownerRes;
  stats.value = statRes;
}
onMounted(loadMeta);

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: {
        'data-testid': 'lead-search-keyword',
        placeholder: '线索编号 / 姓名（脱敏）',
      },
      fieldName: 'keyword',
      label: '关键字',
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
        options: SOURCE_OPTIONS,
        placeholder: '全部来源',
      },
      fieldName: 'source',
      label: '来源',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: ownerOptions.value,
        optionFilterProp: 'label',
        placeholder: '全部负责人',
        showSearch: true,
      },
      fieldName: 'ownerUserId',
      label: '负责人',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '创建日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'leadNo', title: '线索编号', width: 132 },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '姓名（脱敏）',
      width: 100,
    },
    { field: 'phoneMask', title: '手机号（脱敏）', width: 118 },
    {
      field: 'resultLabel',
      slots: { default: 'level' },
      title: '筛查等级',
      width: 96,
    },
    { field: 'sourceLabel', title: '来源', width: 88 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 88,
    },
    {
      field: 'ownerName',
      slots: { default: 'owner' },
      title: '负责人',
      width: 100,
    },
    { field: 'lastFollowAt', title: '最近跟进', width: 148 },
    { field: 'createdAt', title: '创建时间', width: 148 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 78,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusScreenLeadListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

function goDetail(id?: number | string) {
  if (id === undefined || id === null) return;
  router.push({ path: `/screen/lead-detail/${id}` });
}

</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #actions>
      <div class="flex items-center gap-3">
        <span class="text-xs text-gray-500">
          机构筛查线索 · 家长确认转介后自动生成并分配负责人 · 脱敏展示
        </span>
      </div>
    </template>

    <template #child="{ row }">
      <span :data-testid="`lead-child-${row.id}`">{{ row.childName || '-' }}</span>
    </template>
    <template #level="{ row }">
      <BaseStatusTag
        v-if="row.resultLabel"
        :text="row.resultLabel"
        :tone="LEVEL_TONE[row.resultLevel ?? ''] ?? 'blue'"
      />
      <span v-else class="text-gray-400">—</span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || row.status"
        :tone="STATUS_TONE[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #owner="{ row }">
      <span :data-testid="`lead-owner-${row.id}`">{{ row.ownerName || '-' }}</span>
    </template>
    <template #action="{ row }">
      <Button
        size="small"
        type="link"
        :data-testid="`lead-detail-${row.id}`"
        @click="goDetail(row.id)"
      >
        详情
      </Button>
    </template>
  </BaseSearchTablePage>

  <div class="mt-3 grid grid-cols-6 gap-3" data-testid="lead-stats">
    <div
      v-for="item in statCards"
      :key="item.key"
      class="rounded-lg border border-gray-200 bg-white px-4 py-3 dark:border-gray-700 dark:bg-gray-900"
      :data-testid="`lead-stat-${item.key}`"
    >
      <div class="text-xs text-gray-500">{{ item.label }}</div>
      <div class="mt-1 flex items-center gap-2">
        <span class="text-xl font-semibold">{{ item.value }}</span>
        <BaseStatusTag :text="item.label" :tone="item.tone as BaseTone" />
      </div>
    </div>
  </div>
</template>
