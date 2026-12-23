<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusDtxReview } from '#/api/focus/dtxReview';

import { computed, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, message, Modal, Radio, Textarea } from 'ant-design-vue';

import {
  getFocusDtxReviewDetailApi,
  getFocusDtxReviewListApi,
  markFocusDtxReviewApi,
} from '#/api/focus/dtxReview';

defineOptions({ name: 'FocusDtxReviewList' });

const SAFETY_OPTIONS = [
  { label: '正常', value: '0' },
  { label: '敏感词', value: '1' },
  { label: '家长求助', value: '2' },
  { label: '需人工介入', value: '3' },
];
const REVIEWED_OPTIONS = [
  { label: '待抽检', value: '0' },
  { label: '已抽检', value: '1' },
];
const SAFETY_TONE: Record<string, BaseTone> = { '0': 'green', '1': 'red', '2': 'amber', '3': 'red' };
const ENGINE_LABEL: Record<string, string> = { '1': '预置话术', '2': '大模型' };

const tableRef = ref<any>();
const detailOpen = ref(false);
const detailRow = ref<any>(null);
const markOpen = ref(false);
const markRow = ref<any>(null);
const submitting = ref(false);
const markForm = reactive({ result: '1', remark: '' });

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    { component: 'Input', componentProps: { 'data-testid': 'dtx-review-keyword', placeholder: '场次ID / 处方编号 / 儿童 / 场景' }, fieldName: 'keyword', label: '关键字' },
    { component: 'Select', componentProps: { allowClear: true, options: SAFETY_OPTIONS, placeholder: '全部安全标记' }, fieldName: 'safetyFlag', label: '安全标记' },
    { component: 'Select', componentProps: { allowClear: true, options: REVIEWED_OPTIONS, placeholder: '全部抽检状态' }, fieldName: 'reviewedFlag', label: '抽检状态' },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'sessionId', title: '场次ID', width: 180 },
    { field: 'rxNo', title: '处方编号', width: 130 },
    { field: 'childName', title: '儿童(脱敏)', width: 96 },
    { field: 'sceneName', title: '场景', width: 110 },
    { field: 'turnCount', title: '对话轮次', width: 84 },
    { field: 'safetyFlag', title: '安全标记', width: 104, slots: { default: 'safety' } },
    { field: 'engineType', title: '引擎', width: 90, slots: { default: 'engine' } },
    { field: 'modelVersion', title: '话术版本', width: 130 },
    { field: 'reviewedFlag', title: '抽检状态', width: 96, slots: { default: 'reviewed' } },
    { field: 'summaryText', title: '脱敏会话摘要', minWidth: 280, showOverflow: 'tooltip' },
    { field: 'updatedAt', title: '更新时间', width: 152 },
    { field: 'actions', fixed: 'right', slots: { default: 'action' }, title: '操作', width: 124 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: { query: async ({ page }, formValues) => await getFocusDtxReviewListApi(page, formValues ?? {}) },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

async function openDetail(row: FocusDtxReview) {
  try {
    detailRow.value = await getFocusDtxReviewDetailApi(row.id);
    detailOpen.value = true;
  } catch (e: any) {
    message.error(e?.message || '加载抽检详情失败');
  }
}

function openMark(row: FocusDtxReview) {
  markRow.value = row;
  markForm.result = '1';
  markForm.remark = '';
  markOpen.value = true;
}

async function submitMark() {
  if (!markRow.value) return;
  if (markForm.result === '2' && !markForm.remark.trim()) {
    message.warning('标记需整改时必须填写整改意见');
    return;
  }
  submitting.value = true;
  try {
    await markFocusDtxReviewApi(markRow.value.id, { result: markForm.result, remark: markForm.remark.trim() || undefined });
    message.success(markForm.result === '1' ? '已标记合格' : '已标记需整改并通知质量负责人');
    markOpen.value = false;
    tableRef.value?.gridApi?.query();
  } catch (e: any) {
    message.error(e?.message || '标记失败');
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage ref="tableRef" :form-options="formOptions" :grid-options="gridOptions">
    <template #safety="{ row }">
      <BaseStatusTag :text="row.safetyFlagLabel || '正常'" :tone="SAFETY_TONE[row.safetyFlag] || 'green'" />
    </template>
    <template #engine="{ row }">
      <BaseStatusTag :text="ENGINE_LABEL[row.engineType] || row.engineType" :tone="row.engineType === '2' ? 'purple' : 'blue'" />
    </template>
    <template #reviewed="{ row }">
      <BaseStatusTag :text="row.reviewedLabel || (row.reviewedFlag === '1' ? '已抽检' : '待抽检')" :tone="row.reviewedFlag === '1' ? 'green' : 'amber'" />
    </template>
    <template #action="{ row }">
      <Button type="link" size="small" data-testid="dtx-review-detail-btn" @click="openDetail(row)">详情</Button>
      <Button v-if="row.reviewedFlag !== '1'" type="link" size="small" data-testid="dtx-review-mark-btn" @click="openMark(row)">抽检标记</Button>
    </template>
  </BaseSearchTablePage>

  <Modal v-model:open="detailOpen" title="对话抽检详情（仅脱敏摘要）" :footer="null" :width="700">
    <div v-if="detailRow" class="space-y-2 text-sm" data-testid="dtx-review-detail-modal">
      <div class="rounded bg-amber-50 p-2 text-xs text-amber-700">{{ detailRow.notice }}</div>
      <div class="grid grid-cols-2 gap-2">
        <div><span class="text-gray-500">场次ID：</span>{{ detailRow.sessionId }}</div>
        <div><span class="text-gray-500">处方编号：</span>{{ detailRow.rxNo }}</div>
        <div><span class="text-gray-500">儿童（脱敏）：</span>{{ detailRow.childName }}</div>
        <div><span class="text-gray-500">场景：</span>{{ detailRow.sceneName }}（{{ String(detailRow.sceneVersion || '').startsWith('v') ? detailRow.sceneVersion : `v${detailRow.sceneVersion || '-'}` }}）</div>
        <div><span class="text-gray-500">NPC 话术版本：</span>{{ detailRow.npcScriptVersion }}</div>
        <div><span class="text-gray-500">敏感词版本：</span>{{ detailRow.sensitivityVersion || '-' }}</div>
        <div><span class="text-gray-500">引擎：</span>{{ detailRow.engineLabel }} / {{ detailRow.modelVersion }}</div>
        <div><span class="text-gray-500">抽检比例：</span>{{ detailRow.sampleRate }}</div>
        <div><span class="text-gray-500">对话轮次：</span>{{ detailRow.turnCount }}</div>
        <div><span class="text-gray-500">安全标记：</span>{{ detailRow.safetyFlagLabel }}</div>
        <div><span class="text-gray-500">抽检状态：</span>{{ detailRow.reviewedLabel }}</div>
        <div><span class="text-gray-500">抽检人 / 时间：</span>{{ detailRow.reviewerName || '-' }} / {{ detailRow.reviewTime || '-' }}</div>
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">脱敏会话摘要（不展示对话原文，原文不落库）</div>
        <div class="rounded bg-gray-50 p-2 text-sm" data-testid="dtx-review-summary">{{ detailRow.summaryText }}</div>
      </div>
      <div class="text-xs text-gray-500">原始对话存储：{{ detailRow.rawDialogStored ? '是' : '否（仅摘要）' }}</div>
    </div>
  </Modal>

  <Modal v-model:open="markOpen" title="抽检标记" :confirm-loading="submitting" ok-text="提交标记" cancel-text="取消" @ok="submitMark">
    <div class="space-y-3 text-sm" data-testid="dtx-review-mark-modal">
      <div>场次：{{ markRow?.sessionId }}（{{ markRow?.sceneName }}）</div>
      <div>
        <div class="mb-1 text-gray-500">抽检结论</div>
        <Radio.Group v-model:value="markForm.result" data-testid="dtx-review-result">
          <Radio value="1">合格</Radio>
          <Radio value="2">需整改</Radio>
        </Radio.Group>
      </div>
      <div v-if="markForm.result === '2'">
        <div class="mb-1 text-gray-500">整改意见（必填，将通知质量负责人）</div>
        <Textarea v-model:value="markForm.remark" :rows="3" data-testid="dtx-review-remark" placeholder="请填写需整改的具体问题" />
      </div>
    </div>
  </Modal>
</template>
