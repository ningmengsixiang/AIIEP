<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusDtxSession } from '#/api/focus/dtxRx';

import { computed, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, message, Modal } from 'ant-design-vue';

import {
  exportFocusDtxSessionsApi,
  getFocusDtxSessionDetailApi,
  getFocusDtxSessionListApi,
} from '#/api/focus/dtxRx';

defineOptions({ name: 'FocusDtxSessionList' });

const END_REASON_OPTIONS = [
  { label: '正常完成', value: '1' },
  { label: '达到时长上限', value: '2' },
  { label: '一键中止', value: '3' },
  { label: '安全词', value: '4' },
  { label: '异常中断', value: '5' },
];
const END_TONE: Record<string, BaseTone> = { '1': 'green', '2': 'amber', '3': 'red', '4': 'red', '5': 'amber' };
const DEVICE_LABEL: Record<string, string> = { '1': '桌面', '2': 'PICO WebXR', '3': '平板' };

const tableRef = ref<any>();
const detailOpen = ref(false);
const detailRow = ref<any>(null);
const exporting = ref(false);

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    { component: 'Input', componentProps: { 'data-testid': 'dtx-session-rxId', placeholder: '处方ID（数字）' }, fieldName: 'rxId', label: '处方ID' },
    { component: 'Input', componentProps: { 'data-testid': 'dtx-session-childId', placeholder: '儿童ID（数字）' }, fieldName: 'childId', label: '儿童ID' },
    { component: 'Select', componentProps: { allowClear: true, options: END_REASON_OPTIONS, placeholder: '全部结束原因' }, fieldName: 'endReason', label: '结束原因' },
    { component: 'Input', componentProps: { 'data-testid': 'dtx-session-begin', type: 'date' }, fieldName: 'beginDate', label: '开始日期' },
    { component: 'Input', componentProps: { 'data-testid': 'dtx-session-end', type: 'date' }, fieldName: 'endDate', label: '结束日期' },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'sessionId', title: '场次ID', width: 190 },
    { field: 'rxNo', title: '处方编号', width: 150 },
    { field: 'childName', title: '儿童', width: 90 },
    { field: 'sceneCode', title: '场景编码', width: 112 },
    { field: 'sceneName', title: '场景名称', width: 110 },
    { field: 'sceneVersion', title: '场景版本', width: 76 },
    { field: 'startedAt', title: '开始时间', width: 152 },
    { field: 'endedAt', title: '结束时间', width: 152 },
    { field: 'durationSec', title: '时长(秒)', width: 84 },
    { field: 'durationLimitSnapshot', title: '上限快照(秒)', width: 104 },
    { field: 'completionRate', title: '完成度(%)', width: 88 },
    { field: 'interactionRounds', title: '轮次', width: 64 },
    { field: 'initiativeCount', title: '主动发起', width: 76 },
    { field: 'avgReactionMs', title: '平均反应(ms)', width: 106, slots: { default: 'avgRt' } },
    { field: 'endReason', title: '结束原因', width: 130, slots: { default: 'endReason' } },
    { field: 'deviceMode', title: '设备', width: 100, slots: { default: 'device' } },
    { field: 'syncStatus', title: '同步', width: 66, slots: { default: 'sync' } },
    { field: 'actions', fixed: 'right', slots: { default: 'action' }, title: '操作', width: 100 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: { query: async ({ page }, formValues) => await getFocusDtxSessionListApi(page, formValues ?? {}) },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

async function openDetail(row: FocusDtxSession) {
  try {
    detailRow.value = await getFocusDtxSessionDetailApi(row.id);
    detailOpen.value = true;
  } catch (e: any) {
    message.error(e?.message || '加载场次详情失败');
  }
}

async function doExport() {
  exporting.value = true;
  try {
    const values = tableRef.value?.searchFormApi?.getValues?.() || {};
    const blob: any = await exportFocusDtxSessionsApi(values);
    const url = URL.createObjectURL(blob instanceof Blob ? blob : new Blob([blob]));
    const a = document.createElement('a');
    a.href = url;
    a.download = 'dtx-sessions.csv';
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    message.success('场次明细已导出');
  } catch (e: any) {
    message.error(e?.message || '导出失败');
  } finally {
    exporting.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage ref="tableRef" :form-options="formOptions" :grid-options="gridOptions">
    <template #toolbar-tools>
      <Button type="primary" :loading="exporting" data-testid="dtx-session-export" @click="doExport">导出 CSV</Button>
    </template>
    <template #avgRt="{ row }">
      {{ row.avgReactionMs ?? '-' }}
    </template>
    <template #endReason="{ row }">
      <BaseStatusTag :text="row.endReasonLabel || '-'" :tone="END_TONE[row.endReason] || 'blue'" />
      <BaseStatusTag v-if="row.truncated" text="已截断" tone="amber" />
    </template>
    <template #device="{ row }">
      {{ DEVICE_LABEL[row.deviceMode] || row.deviceMode || '-' }}
    </template>
    <template #sync="{ row }">
      {{ row.syncStatus === '1' ? '已同步' : '待同步' }}
    </template>
    <template #action="{ row }">
      <Button type="link" size="small" data-testid="dtx-session-detail-btn" @click="openDetail(row)">详情</Button>
    </template>
  </BaseSearchTablePage>

  <Modal v-model:open="detailOpen" title="场次详情" :footer="null" :width="640">
    <div v-if="detailRow" class="space-y-2 text-sm" data-testid="dtx-session-detail-modal">
      <div class="grid grid-cols-2 gap-2">
        <div><span class="text-gray-500">场次ID：</span>{{ detailRow.sessionId }}</div>
        <div><span class="text-gray-500">处方编号：</span>{{ detailRow.rxNo }}</div>
        <div><span class="text-gray-500">场景：</span>{{ detailRow.sceneName }}（v{{ detailRow.sceneVersion }}）</div>
        <div><span class="text-gray-500">设备模式：</span>{{ DEVICE_LABEL[detailRow.deviceMode] || detailRow.deviceMode }}</div>
        <div><span class="text-gray-500">开始时间：</span>{{ detailRow.startedAt }}</div>
        <div><span class="text-gray-500">结束时间：</span>{{ detailRow.endedAt || '-' }}</div>
        <div><span class="text-gray-500">时长 / 上限：</span>{{ detailRow.durationSec }}s / {{ detailRow.durationLimitSnapshot }}s</div>
        <div><span class="text-gray-500">完成度：</span>{{ detailRow.completionRate }}%</div>
        <div><span class="text-gray-500">互动轮次：</span>{{ detailRow.interactionRounds }}</div>
        <div><span class="text-gray-500">主动发起：</span>{{ detailRow.initiativeCount }}</div>
        <div><span class="text-gray-500">平均反应时：</span>{{ detailRow.avgReactionMs ?? '-' }} ms</div>
        <div><span class="text-gray-500">结束原因：</span>{{ detailRow.endReasonLabel }}</div>
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">安全确认快照</div>
        <pre class="max-h-32 overflow-auto rounded bg-gray-50 p-2 text-xs">{{ JSON.stringify(detailRow.safetyConfirmJson, null, 2) }}</pre>
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">目标命中记录</div>
        <pre class="max-h-32 overflow-auto rounded bg-gray-50 p-2 text-xs">{{ JSON.stringify(detailRow.targetHitsJson, null, 2) }}</pre>
      </div>
    </div>
  </Modal>
</template>
