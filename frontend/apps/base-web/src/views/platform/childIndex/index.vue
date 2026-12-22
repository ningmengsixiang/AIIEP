<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusGlobalIndexCandidate,
  FocusGlobalIndexCreateForm,
  FocusGlobalIndexCreateResult,
} from '#/api/focus/globalIndex';

import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  DatePicker,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  createFocusGlobalIndexApi,
  getFocusGlobalIndexListApi,
} from '#/api/focus/globalIndex';

defineOptions({ name: 'FocusGlobalIndexList' });

const STATUS_LABELS: Record<string, string> = {
  '1': '正常',
  '2': '已合并',
  '3': '已停用',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'blue',
  '3': 'red',
};
const MATCH_TYPE_LABELS: Record<string, string> = {
  ASSIST_KEY: '辅助键命中',
  BOTH: '匹配键 + 辅助键',
  MATCH_KEY: '匹配键命中',
};

const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:globalIndex:add'));
const canMerge = computed(() => hasPerm('focus:globalIndex:merge'));

const refreshKey = ref(0);
const pageKey = computed(() => String(refreshKey.value));

const statusOptions = Object.entries(STATUS_LABELS).map(([value, label]) => ({
  label,
  value,
}));

function statusText(value?: string) {
  return value ? (STATUS_LABELS[value] ?? value) : '-';
}
function matchTypeText(value?: string) {
  return value ? (MATCH_TYPE_LABELS[value] ?? value) : '-';
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '如 GL-2026-000001' },
      fieldName: 'globalNo',
      label: 'GL 编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '姓名（精确匹配）' },
      fieldName: 'name',
      label: '姓名',
    },
    {
      component: 'Input',
      componentProps: { maxlength: 4, placeholder: '4 位数字' },
      fieldName: 'phoneTail4',
      label: '手机号后四位',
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
      component: 'Input',
      componentProps: { placeholder: '行政区划码' },
      fieldName: 'regionCode',
      label: '区域',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'globalNo', title: 'GL 编号', width: 140 },
    { field: 'nameMask', title: '姓名（脱敏）', width: 104 },
    { field: 'phoneTail4', title: '手机号后四位', width: 106 },
    { field: 'birthDate', title: '出生日期', width: 96 },
    { field: 'regionCode', title: '区域', width: 80 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 80,
    },
    {
      field: 'duplicateCandidateFlag',
      slots: { default: 'duplicate' },
      title: '疑似重复',
      width: 86,
    },
    {
      field: 'linkCount',
      slots: { default: 'linkCount' },
      title: '有效挂接数',
      width: 88,
    },
    {
      field: 'mergedIntoNo',
      slots: { default: 'mergedInto' },
      title: '合并入',
      width: 140,
    },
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
        await getFocusGlobalIndexListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

function goDetail(id?: number | string) {
  if (id === undefined || id === null) return;
  router.push({ path: `/platform-govern/child-index-detail/${id}` });
}

/* ===== 新建主索引 ===== */
const createOpen = ref(false);
const createSubmitting = ref(false);
const createForm = reactive<FocusGlobalIndexCreateForm>({
  name: '',
  phone: '',
  birthDate: '',
  guardianName: '',
  guardianIdTail4: '',
  regionCode: '',
  remark: '',
});

function resetCreateForm() {
  createForm.name = '';
  createForm.phone = '';
  createForm.birthDate = '';
  createForm.guardianName = '';
  createForm.guardianIdTail4 = '';
  createForm.regionCode = '';
  createForm.remark = '';
}

function openCreate() {
  resetCreateForm();
  createOpen.value = true;
}

function maskPhoneInput(value: string) {
  return value.replaceAll(/\D/g, '');
}

async function submitCreate() {
  const name = createForm.name.trim();
  const phone = maskPhoneInput(createForm.phone);
  if (!name || !phone || !createForm.birthDate) {
    message.warning('请完整填写匹配键：姓名、手机号、出生日期');
    return;
  }
  if (phone.length < 4) {
    message.warning('手机号至少填写 4 位数字');
    return;
  }
  const guardianIdTail4 = createForm.guardianIdTail4?.trim();
  if (guardianIdTail4 && guardianIdTail4.length !== 4) {
    message.warning('证件尾号仅允许填写 4 位，禁止传入完整证件号');
    return;
  }
  createSubmitting.value = true;
  try {
    const result = await createFocusGlobalIndexApi({
      name,
      phone,
      birthDate: createForm.birthDate,
      guardianName: createForm.guardianName?.trim() || undefined,
      guardianIdTail4: guardianIdTail4 || undefined,
      regionCode: createForm.regionCode?.trim() || undefined,
      remark: createForm.remark?.trim() || undefined,
    });
    createOpen.value = false;
    refreshKey.value++;
    handleCreateResult(result);
  } finally {
    createSubmitting.value = false;
  }
}

/* ===== 新建结果 / 疑似重复提示（只提示，不自动合并） ===== */
const duplicateResultOpen = ref(false);
const lastCreated = ref<FocusGlobalIndexCreateResult>();

function handleCreateResult(result: FocusGlobalIndexCreateResult) {
  lastCreated.value = result;
  const candidates = result.duplicateCandidates ?? [];
  if (candidates.length > 0) {
    duplicateResultOpen.value = true;
    return;
  }
  message.success(`主索引已创建：${result.globalNo ?? result.id}`);
}

const candidateColumns = [
  { dataIndex: 'globalNo', key: 'globalNo', title: 'GL 编号', width: 140 },
  { dataIndex: 'nameMask', key: 'nameMask', title: '姓名（脱敏）', width: 96 },
  { dataIndex: 'phoneTail4', key: 'phoneTail4', title: '手机尾号', width: 84 },
  { dataIndex: 'birthDate', key: 'birthDate', title: '出生日期', width: 100 },
  { dataIndex: 'matchType', key: 'matchType', title: '命中类型', width: 128 },
];

function closeDuplicateResult() {
  duplicateResultOpen.value = false;
}
function viewCreatedDetail() {
  const id = lastCreated.value?.id;
  duplicateResultOpen.value = false;
  goDetail(id);
}
function viewCandidateDetail(candidate: FocusGlobalIndexCandidate) {
  duplicateResultOpen.value = false;
  goDetail(candidate.id);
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
          平台运营端 · 疑似重复仅提示，不自动合并
        </span>
        <Button v-if="canAdd" type="primary" @click="openCreate">
          新增主索引
        </Button>
      </div>
    </template>

    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #duplicate="{ row }">
      <BaseStatusTag
        v-if="row.duplicateCandidateFlag === '1'"
        text="疑似重复"
        tone="amber"
      />
      <span v-else>-</span>
    </template>
    <template #linkCount="{ row }">
      {{ row.linkCount ?? 0 }}
    </template>
    <template #mergedInto="{ row }">
      <span v-if="row.mergedIntoNo">{{ row.mergedIntoNo }}</span>
      <span v-else>-</span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row.id)">
        详情
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 新建主索引 -->
  <Modal
    v-model:open="createOpen"
    :confirm-loading="createSubmitting"
    ok-text="创建主索引"
    title="新建全域儿童主索引"
    width="700px"
    @ok="submitCreate"
  >
    <Alert
      class="mb-3"
      message="仅平台运营端可新建（GL-YYYY-######，按年重置）。姓名 + 手机号 + 出生日期为匹配键；命中疑似重复时仅脱敏提示并置标记，绝不自动合并。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="姓名" required>
          <Input
            v-model:value="createForm.name"
            :maxlength="50"
            placeholder="请输入儿童姓名（加密存储）"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="手机号" required>
          <Input
            v-model:value="createForm.phone"
            :maxlength="20"
            placeholder="监护人手机号（加密存储）"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="出生日期" required>
          <DatePicker
            v-model:value="createForm.birthDate"
            class="w-full"
            placeholder="选择出生日期"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="区域（辅助键）">
          <Input
            v-model:value="createForm.regionCode"
            :maxlength="20"
            placeholder="行政区划码（可选）"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="监护人姓名（辅助键）">
          <Input
            v-model:value="createForm.guardianName"
            :maxlength="50"
            placeholder="可选，仅用于人工复核参考"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="监护人证件尾号4位（辅助键）">
          <Input
            v-model:value="createForm.guardianIdTail4"
            :maxlength="4"
            placeholder="仅填 4 位，禁止完整证件号"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="createForm.remark"
            :maxlength="500"
            placeholder="可选，最多 500 字"
            :rows="2"
            show-count
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 新建结果：脱敏疑似重复候选（仅提示） -->
  <Modal
    v-model:open="duplicateResultOpen"
    :footer="null"
    title="主索引已创建 · 发现疑似重复候选（仅提示）"
    width="820px"
  >
    <Alert
      class="mb-3"
      message="已创建的主索引未与任何候选合并。请人工复核脱敏信息后，在详情页执行合并；合并须填写原因并全程审计、可回滚。"
      show-icon
      type="warning"
    />
    <p v-if="lastCreated" class="mb-3 text-sm text-gray-600">
      新建主索引：{{ lastCreated.globalNo }}；命中匹配键 / 辅助键的候选共
      {{ lastCreated.duplicateCandidates?.length ?? 0 }} 条
    </p>
    <Table
      :columns="candidateColumns"
      :data-source="lastCreated?.duplicateCandidates ?? []"
      :pagination="false"
      row-key="id"
      size="small"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'matchType'">
          <BaseStatusTag
            :text="matchTypeText(record.matchType)"
            :tone="record.matchType === 'MATCH_KEY' ? 'orange' : 'blue'"
          />
        </template>
      </template>
    </Table>
    <div class="mt-4 flex justify-end gap-2">
      <Button @click="closeDuplicateResult">关闭</Button>
      <Button v-if="canMerge" type="primary" @click="viewCreatedDetail">
        去详情页人工复核
      </Button>
      <Button v-else type="primary" @click="viewCreatedDetail">
        查看新主索引详情
      </Button>
    </div>
    <div class="mt-2 text-right text-xs text-gray-500">
      可逐个查看候选：
      <Button
        v-for="candidate in lastCreated?.duplicateCandidates ?? []"
        :key="String(candidate.id)"
        class="px-1"
        size="small"
        type="link"
        @click="viewCandidateDetail(candidate)"
      >
        {{ candidate.globalNo }}（{{ candidate.nameMask }} / 尾号{{
          candidate.phoneTail4 || '-'
        }}）
      </Button>
    </div>
  </Modal>
</template>