<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusAiLog } from '#/api/focus/ai';

import { computed, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  message,
  Modal,
} from 'ant-design-vue';

import { adoptFocusAiLogApi, getFocusAiLogListApi } from '#/api/focus/ai';

defineOptions({ name: 'FocusAiLog' });

const SCENE_OPTIONS = [
  { label: '计划建议', value: '1' },
  { label: '报告解读', value: '2' },
  { label: '政策问答', value: '3' },
];
const ADOPTED_OPTIONS = [
  { label: '已采纳', value: '1' },
  { label: '未采纳', value: '0' },
];

const accessStore = useAccessStore();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canAdopt = computed(() => hasPerm('focus:ai:use'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();

function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: SCENE_OPTIONS,
        placeholder: '全部场景',
      },
      fieldName: 'scene',
      label: '场景',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: ADOPTED_OPTIONS,
        placeholder: '全部采纳状态',
      },
      fieldName: 'adopted',
      label: '采纳',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '输入摘要关键字' },
      fieldName: 'keyword',
      label: '关键字',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '使用日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 55 },
    {
      field: 'createTime',
      slots: { default: 'time' },
      title: '使用时间',
      width: 155,
    },
    {
      field: 'sceneLabel',
      slots: { default: 'scene' },
      title: '场景',
      width: 100,
    },
    {
      field: 'userName',
      title: '使用人',
      width: 110,
    },
    {
      field: 'inputDigest',
      title: '输入摘要（脱敏）',
      minWidth: 220,
    },
    {
      field: 'modelVersion',
      title: '模型版本',
      width: 140,
    },
    {
      field: 'adopted',
      slots: { default: 'adopted' },
      title: '采纳',
      width: 130,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 130,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusAiLogListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

/* ===== 详情 ===== */
const detailOpen = ref(false);
const detail = ref<FocusAiLog>();
const outputPretty = computed(() => {
  if (!detail.value?.outputJson) {
    return '-';
  }
  try {
    return JSON.stringify(JSON.parse(detail.value.outputJson), null, 2);
  } catch {
    return detail.value.outputJson;
  }
});

function openDetail(row: FocusAiLog) {
  detail.value = row;
  detailOpen.value = true;
}

async function handleAdopt(row: FocusAiLog) {
  if (row.adopted === '1') {
    return;
  }
  await adoptFocusAiLogApi(row.id);
  message.success('已标记采纳，仅留痕不自动写入正式数据');
  if (detail.value && String(detail.value.id) === String(row.id)) {
    detail.value = { ...detail.value, adopted: '1' };
  }
  reloadTable();
}

function fmtTime(value?: string) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '-';
}
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #extra>
      <BaseStatusTag
        text="AI 使用记录仅追加、不可删除；非管理员仅可见本人记录"
        tone="purple"
      />
    </template>
    <template #time="{ row }">
      {{ fmtTime(row.createTime) }}
    </template>
    <template #scene="{ row }">
      <BaseStatusTag :text="row.sceneLabel || row.scene || '-'" tone="purple" />
    </template>
    <template #adopted="{ row }">
      <BaseStatusTag
        :text="row.adopted === '1' ? '已采纳' : '未采纳'"
        :tone="row.adopted === '1' ? 'green' : 'orange'"
      />
      <div v-if="row.adoptedTime" class="al-sub">
        {{ fmtTime(row.adoptedTime) }}
      </div>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">查看</Button>
      <Button
        v-if="canAdopt && row.adopted !== '1'"
        size="small"
        type="link"
        @click="handleAdopt(row)"
      >
        采纳
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    title="AI 使用记录详情"
    wrap-class-name="base-modal-lg"
  >
    <Descriptions bordered :column="2" size="small">
      <DescriptionsItem label="使用时间">
        {{ fmtTime(detail?.createTime) }}
      </DescriptionsItem>
      <DescriptionsItem label="使用人">
        {{ detail?.userName || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="场景">
        {{ detail?.sceneLabel || detail?.scene || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="模型版本">
        {{ detail?.modelVersion || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="采纳状态">
        <BaseStatusTag
          :text="detail?.adopted === '1' ? '已采纳' : '未采纳'"
          :tone="detail?.adopted === '1' ? 'green' : 'orange'"
        />
        <span v-if="detail?.adoptedTime" class="al-sub">
          {{ fmtTime(detail.adoptedTime) }}
        </span>
      </DescriptionsItem>
      <DescriptionsItem label="输入摘要">
        {{ detail?.inputDigest || '-' }}
      </DescriptionsItem>
      <DescriptionsItem :span="2" label="输出内容（AI 生成）">
        <pre class="al-json">{{ outputPretty }}</pre>
      </DescriptionsItem>
    </Descriptions>
  </Modal>
</template>

<style scoped>
.al-sub {
  margin-left: 6px;
  font-size: 12px;
  color: #8c8c8c;
}

.al-json {
  max-height: 360px;
  margin: 0;
  overflow: auto;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
  white-space: pre-wrap;
}
</style>
