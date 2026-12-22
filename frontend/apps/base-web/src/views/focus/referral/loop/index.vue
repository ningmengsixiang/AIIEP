<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusReferralLoopCreateForm } from '#/api/focus/referralLoop';

import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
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
  createFocusReferralLoopApi,
  getFocusReferralLoopListApi,
} from '#/api/focus/referralLoop';

defineOptions({ name: 'FocusReferralLoopList' });

const STATUS_LABELS: Record<string, string> = {
  '0': '草稿',
  '1': '待家长确认',
  '2': '待接收',
  '3': '已接案',
  '4': '服务中',
  '5': '已完成',
  '6': '已关闭',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'amber',
  '2': 'blue',
  '3': 'teal',
  '4': 'purple',
  '5': 'green',
  '6': 'red',
};
const SOURCE_LABELS: Record<string, string> = {
  '1': '筛查转介',
  '2': '机构转介',
  '3': '手动转介',
};
const SCOPE_LABELS: Record<string, string> = {
  '1': '仅报告摘要',
  '2': '报告全文',
  '3': '评估',
  '4': '计划',
};

const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:referralLoop:add'));

const refreshKey = ref(0);
const pageKey = computed(() => String(refreshKey.value));

const statusOptions = Object.entries(STATUS_LABELS).map(([value, label]) => ({
  label,
  value,
}));
const sourceOptions = Object.entries(SOURCE_LABELS).map(([value, label]) => ({
  label,
  value,
}));
const scopeOptions = Object.entries(SCOPE_LABELS).map(([value, label]) => ({
  label,
  value,
}));

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '如 RL-2612-0001' },
      fieldName: 'referralNo',
      label: '转介编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '转出（我发起）', value: 'out' },
          { label: '转入（接收）', value: 'in' },
        ],
        placeholder: '全部',
      },
      fieldName: 'direction',
      label: '方向',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: statusOptions,
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: sourceOptions,
        placeholder: '全部',
      },
      fieldName: 'sourceType',
      label: '来源',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'referralNo', title: '转介编号', width: 118 },
    {
      field: 'direction',
      slots: { default: 'direction' },
      title: '方向',
      width: 60,
    },
    { field: 'childName', title: '儿童（脱敏）', width: 86 },
    {
      field: 'parties',
      slots: { default: 'parties' },
      title: '发起机构 → 接收机构',
      width: 190,
    },
    {
      field: 'sourceType',
      slots: { default: 'sourceType' },
      title: '来源',
      width: 84,
    },
    {
      field: 'shareScope',
      slots: { default: 'shareScope' },
      title: '共享范围 / 期限',
      width: 124,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 88,
    },
    { field: 'expireAt', title: '到期时间', width: 148 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 72,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusReferralLoopListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

function goDetail(id?: number | string) {
  if (id === undefined || id === null) return;
  router.push({ path: `/lifecycle/loop-detail/${id}` });
}

/* ===== 新建转介草稿 ===== */
const createOpen = ref(false);
const createSubmitting = ref(false);
const createForm = reactive<FocusReferralLoopCreateForm>({
  childId: '',
  toTenantId: '',
  sourceType: '2',
  shareScope: '1',
  shareDays: 30,
  purpose: '',
});

function openCreate() {
  createForm.childId = '';
  createForm.toTenantId = '';
  createForm.sourceType = '2';
  createForm.shareScope = '1';
  createForm.shareDays = 30;
  createForm.purpose = '';
  createOpen.value = true;
}

async function submitCreate() {
  if (!createForm.childId || !createForm.toTenantId) {
    message.warning('请填写儿童 ID 与接收机构租户编号');
    return;
  }
  if (!createForm.purpose.trim()) {
    message.warning('请填写转介用途');
    return;
  }
  createSubmitting.value = true;
  try {
    const res = await createFocusReferralLoopApi({
      childId: String(createForm.childId).trim(),
      toTenantId: createForm.toTenantId.trim(),
      sourceType: createForm.sourceType,
      sourceScreenId: createForm.sourceScreenId || undefined,
      shareScope: createForm.shareScope,
      shareDays: Number(createForm.shareDays),
      purpose: createForm.purpose.trim(),
    });
    message.success(`转介草稿已创建：${res.referralNo ?? res.id}`);
    createOpen.value = false;
    refreshKey.value += 1;
  } finally {
    createSubmitting.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    :key="pageKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <div class="flex items-center gap-3">
        <span class="text-xs text-gray-500">
          跨机构转介闭环 · 7 天家长确认 / 接收计时 · 到期前 24 小时提醒
        </span>
        <Button v-if="canAdd" type="primary" @click="openCreate">
          新建转介
        </Button>
      </div>
    </template>

    <template #direction="{ row }">
      <BaseStatusTag
        :text="row.direction === 'out' ? '转出' : '转入'"
        :tone="row.direction === 'out' ? 'blue' : 'purple'"
      />
    </template>
    <template #parties="{ row }">
      <div class="text-xs leading-5">
        <div>{{ row.fromTenantName || row.fromTenantId }}</div>
        <div class="text-gray-400">↓ {{ row.toTenantName || row.toTenantId }}</div>
      </div>
    </template>
    <template #sourceType="{ row }">
      {{ SOURCE_LABELS[row.sourceType] ?? row.sourceType }}
    </template>
    <template #shareScope="{ row }">
      {{ SCOPE_LABELS[row.shareScope] ?? row.shareScope }} / {{ row.shareDays }}天
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="STATUS_LABELS[row.status] ?? row.status"
        :tone="STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row.id)">
        详情
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="createOpen"
    :confirm-loading="createSubmitting"
    ok-text="创建草稿"
    title="新建跨机构转介"
    width="680px"
    @ok="submitCreate"
  >
    <Alert
      class="mb-3"
      message="RL-yymm-0001；草稿提交后进入「待家长确认」，7 天内未确认自动关闭；家长确认后生成共享授权（SG）并进入「待接收」。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="grid grid-cols-2 gap-x-4">
        <FormItem label="儿童档案 ID" required>
          <Input v-model:value="createForm.childId" placeholder="当前机构儿童 ID" />
        </FormItem>
        <FormItem label="接收机构租户编号" required>
          <Input v-model:value="createForm.toTenantId" placeholder="如 919652" />
        </FormItem>
        <FormItem label="转介来源" required>
          <Select v-model:value="createForm.sourceType" :options="sourceOptions" />
        </FormItem>
        <FormItem label="共享范围" required>
          <Select v-model:value="createForm.shareScope" :options="scopeOptions" />
        </FormItem>
        <FormItem label="共享期限（天，1–30；筛查最长 90）" required>
          <InputNumber v-model:value="createForm.shareDays" :max="90" :min="1" class="w-full" />
        </FormItem>
        <FormItem label="来源筛查记录 ID（可选）">
          <Input v-model:value="createForm.sourceScreenId" placeholder="同筛查记录仅允许 1 张有效转介单" />
        </FormItem>
      </div>
      <FormItem label="转介用途" required>
        <Textarea
          v-model:value="createForm.purpose"
          :maxlength="500"
          :rows="3"
          placeholder="说明转介目的与期望服务"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>
</template>