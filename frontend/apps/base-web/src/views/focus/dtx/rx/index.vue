<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusDtxRx } from '#/api/focus/dtxRx';

import { computed } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import { getFocusDtxRxListApi } from '#/api/focus/dtxRx';

defineOptions({ name: 'FocusDtxRxList' });

const STATUS_OPTIONS = [
  { label: '草稿', value: '0' },
  { label: '执行中', value: '1' },
  { label: '已完成', value: '2' },
  { label: '已停用', value: '3' },
];
const STATUS_TONE: Record<string, BaseTone> = { '0': 'amber', '1': 'blue', '2': 'green', '3': 'red' };

const router = useRouter();

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    { component: 'Input', componentProps: { 'data-testid': 'dtx-rx-keyword', placeholder: '处方编号 / 儿童姓名' }, fieldName: 'keyword', label: '关键字' },
    { component: 'Select', componentProps: { allowClear: true, options: STATUS_OPTIONS, placeholder: '全部状态' }, fieldName: 'status', label: '状态' },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'rxNo', title: '处方编号', width: 160 },
    { field: 'childName', title: '儿童', width: 100 },
    { field: 'iepVersion', title: 'IEP 版本', width: 86, slots: { default: 'iepVersion' } },
    { field: 'sceneCount', title: '场景数', width: 72 },
    { field: 'frequencyPerWeek', title: '次/周', width: 68 },
    { field: 'durationLimitMin', title: '单次上限(分)', width: 104 },
    { field: 'cycleStart', title: '周期开始', width: 104 },
    { field: 'cycleEnd', title: '周期结束', width: 104 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 88 },
    { field: 'sessionCount', title: '已完成场次', width: 90 },
    { field: 'prescriberName', title: '开方人', width: 88 },
    { field: 'updatedAt', title: '更新时间', width: 152 },
    { field: 'actions', fixed: 'right', slots: { default: 'action' }, title: '操作', width: 150 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: { query: async ({ page }, formValues) => await getFocusDtxRxListApi(page, formValues ?? {}) },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

function openCreate() {
  router.push('/dtx/rx-detail/new');
}

function openDetail(row: FocusDtxRx) {
  router.push(`/dtx/rx-detail/${row.id}`);
}
</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #toolbar-tools>
      <Button type="primary" data-testid="dtx-rx-create" @click="openCreate">新建处方</Button>
    </template>
    <template #iepVersion="{ row }">
      <span>v{{ row.iepVersion ?? '-' }}</span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :tone="STATUS_TONE[row.status] || 'blue'" :text="row.statusLabel || '-'" />
    </template>
    <template #action="{ row }">
      <Button type="link" size="small" data-testid="dtx-rx-detail-btn" @click="openDetail(row)">详情</Button>
    </template>
  </BaseSearchTablePage>
</template>
