<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type { FocusFamilyObservation } from '#/api/focus/familySupport';

import { computed, onMounted, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  message,
  Modal,
  Radio,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  getFamilyObservationDetailApi,
  getFamilyObservationListApi,
  guidanceMediaUrl,
  reviewFamilyObservationApi,
} from '#/api/focus/familySupport';

defineOptions({ name: 'FocusFamilyObservation' });

const STATUS_OPTIONS = [
  { label: '已提交', value: '1' },
  { label: '已复核', value: '2' },
  { label: '已退回', value: '3' },
];
const STATUS_TONES: Record<string, BaseTone> = {
  '1': 'amber',
  '2': 'green',
  '3': 'red',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canReviewPerm = computed(() => hasPerm('focus:familyObs:review'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

const children = ref<FocusChild[]>([]);
const childOptions = computed(() =>
  children.value.map((c) => ({
    label: `${c.name ?? '未命名'}${c.childNo ? ` · ${c.childNo}` : ''}`,
    value: String(c.id),
  })),
);
async function loadChildren() {
  const res = await getFocusChildListApi(
    { currentPage: 1, pageSize: 300 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  children.value = res.items ?? [];
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '观察表现 / 频次关键字' },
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
        options: [
          { label: '家庭', value: '1' },
          { label: '外出', value: '2' },
        ],
        placeholder: '全部场景',
      },
      fieldName: 'scene',
      label: '场景',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '复核状态',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'id', title: '记录ID', width: 180 },
    { field: 'childNo', title: '儿童编号', width: 140 },
    { field: 'childNameMask', title: '儿童', width: 88 },
    { field: 'guardianNameMask', title: '提交家长', width: 90 },
    { field: 'sceneLabel', title: '场景', width: 70 },
    { field: 'behaviorLabels', slots: { default: 'tags' }, title: '行为标签', width: 150 },
    { field: 'freqOrDuration', title: '频次/时长', width: 110 },
    { field: 'contextDesc', slots: { default: 'desc' }, title: '观察表现', minWidth: 200 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 84 },
    { field: 'reviewerName', title: '复核人', width: 88 },
    { field: 'createTime', title: '提交时间', width: 150 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 130 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFamilyObservationListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

/* ===== 详情 ===== */
const detailOpen = ref(false);
const detailLoading = ref(false);
const detail = ref<FocusFamilyObservation>();

async function openDetail(row: FocusFamilyObservation) {
  detailOpen.value = true;
  detailLoading.value = true;
  detail.value = row;
  try {
    detail.value = await getFamilyObservationDetailApi(row.id);
  } catch (error: any) {
    message.error(error?.message || '加载详情失败');
  } finally {
    detailLoading.value = false;
  }
}

/* ===== 复核 / 退回 ===== */
const reviewOpen = ref(false);
const reviewRow = ref<FocusFamilyObservation>();
const reviewPass = ref(true);
const reviewComment = ref('');
const reviewSubmitting = ref(false);
function openReview(row: FocusFamilyObservation) {
  reviewRow.value = row;
  reviewPass.value = true;
  reviewComment.value = '';
  reviewOpen.value = true;
}
async function confirmReview() {
  if (!reviewRow.value) return;
  if (!reviewComment.value.trim()) {
    message.warning('请填写复核意见');
    return;
  }
  reviewSubmitting.value = true;
  try {
    await reviewFamilyObservationApi(reviewRow.value.id, {
      pass: reviewPass.value,
      comment: reviewComment.value.trim(),
    });
    message.success(reviewPass.value ? '已复核通过' : '已退回家长观察');
    reviewOpen.value = false;
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '复核失败');
  } finally {
    reviewSubmitting.value = false;
  }
}

onMounted(() => {
  void loadChildren();
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #extra>
      <BaseStatusTag
        text="家长原始提交只读保留；复核仅改状态与意见；同步镜像观察记录只读、不进评估分"
        tone="purple"
      />
    </template>

    <template #tags="{ row }">
      <span>{{ (row.behaviorLabels ?? []).join('、') || '-' }}</span>
    </template>
    <template #desc="{ row }">
      <span class="obs-desc">{{ row.contextDesc || '-' }}</span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || '-'"
        :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <div class="obs-actions">
        <Button class="btn-obs-detail" size="small" type="link" @click="openDetail(row)">
          详情
        </Button>
        <Button
          v-if="row.canReview && canReviewPerm"
          class="btn-obs-review"
          size="small"
          type="link"
          @click="openReview(row)"
        >
          复核
        </Button>
      </div>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    :loading="detailLoading"
    title="家庭观察详情（家长原文只读）"
    width="720px"
  >
    <div v-if="detail" class="obs-detail-modal">
      <Descriptions :column="2" bordered size="small">
        <DescriptionsItem label="记录ID">{{ detail.id }}</DescriptionsItem>
        <DescriptionsItem label="状态">
          <BaseStatusTag
            :text="detail.statusLabel || '-'"
            :tone="STATUS_TONES[detail.status ?? ''] ?? 'blue'"
          />
        </DescriptionsItem>
        <DescriptionsItem label="儿童">
          {{ detail.childNameMask || '-' }}（{{ detail.childNo || '-' }}）
        </DescriptionsItem>
        <DescriptionsItem label="提交家长">{{ detail.guardianNameMask || '-' }}</DescriptionsItem>
        <DescriptionsItem label="场景">{{ detail.sceneLabel || '-' }}</DescriptionsItem>
        <DescriptionsItem label="频次 / 时长">{{ detail.freqOrDuration || '-' }}</DescriptionsItem>
        <DescriptionsItem label="行为标签" :span="2">
          {{ (detail.behaviorLabels ?? []).join('、') || '-' }}
        </DescriptionsItem>
        <DescriptionsItem label="观察表现" :span="2">
          <div class="obs-full-text">{{ detail.contextDesc }}</div>
        </DescriptionsItem>
        <DescriptionsItem label="照片" :span="2">
          <div v-if="detail.photoFileIds?.length" class="obs-photos">
            <a
              v-for="(fid, idx) in detail.photoFileIds"
              :key="fid"
              :href="guidanceMediaUrl(fid)"
              target="_blank"
              rel="noreferrer"
            >
              <img :alt="`家庭观察照片${idx + 1}`" :src="guidanceMediaUrl(fid)" />
            </a>
          </div>
          <span v-else>-</span>
        </DescriptionsItem>
        <DescriptionsItem label="镜像观察记录" :span="2">
          <span v-if="detail.mirrorObservationId">
            #{{ detail.mirrorObservationId }}（家庭来源，只读摘要，不可在本页修改）
          </span>
          <span v-else>-</span>
        </DescriptionsItem>
        <DescriptionsItem label="提交时间">{{ detail.createTime || '-' }}</DescriptionsItem>
        <DescriptionsItem label="复核人">{{ detail.reviewerName || '-' }}</DescriptionsItem>
        <DescriptionsItem label="复核意见" :span="2">
          {{ detail.reviewComment || '-' }}
        </DescriptionsItem>
      </Descriptions>
    </div>
  </Modal>

  <Modal
    v-model:open="reviewOpen"
    :confirm-loading="reviewSubmitting"
    ok-text="提交复核"
    title="复核家庭观察"
    @ok="confirmReview"
  >
    <div class="obs-review-summary">
      <div><b>儿童：</b>{{ reviewRow?.childNameMask }}（{{ reviewRow?.childNo }}）</div>
      <div><b>观察表现：</b>{{ reviewRow?.contextDesc }}</div>
    </div>
    <div class="obs-review-label">复核结果</div>
    <Radio.Group v-model:value="reviewPass" class="obs-review-pass">
      <Radio :value="true">复核通过</Radio>
      <Radio :value="false">退回家长</Radio>
    </Radio.Group>
    <div class="obs-review-label">复核意见（必填）</div>
    <Textarea
      v-model:value="reviewComment"
      class="obs-review-comment"
      :maxlength="500"
      :rows="4"
      placeholder="填写复核意见或退回原因，家长端可见"
      show-count
    />
  </Modal>
</template>

<style scoped>
.obs-desc {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.obs-actions {
  display: flex;
  gap: 2px;
}

.obs-full-text {
  max-height: 140px;
  overflow: auto;
  line-height: 1.7;
  white-space: pre-wrap;
}

.obs-photos {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.obs-photos img {
  width: 96px;
  height: 96px;
  object-fit: cover;
  border: 1px solid #e5e8e6;
  border-radius: 6px;
}

.obs-review-summary {
  padding: 8px 10px;
  margin-bottom: 10px;
  font-size: 13px;
  line-height: 1.7;
  background: #f6f8f7;
  border-radius: 6px;
}

.obs-review-label {
  margin: 10px 0 6px;
  font-weight: 600;
}
</style>
