<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type {
  FocusConsentRecord,
  FocusConsentSignForm,
  FocusConsentValid,
} from '#/api/focus/consent';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';

import { useRoute } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Checkbox,
  DatePicker,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Tag,
  Textarea,
} from 'ant-design-vue';
import dayjs from 'dayjs';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  getFocusConsentListApi,
  getFocusConsentValidApi,
  signFocusConsentApi,
  withdrawFocusConsentApi,
} from '#/api/focus/consent';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusConsentList' });

/** 同意范围位：1 评估与训练数据 / 2 影像与眼动数据 / 4 向转介机构共享 */
const SCOPE_ASSESS_TRAIN = 1;
const SCOPE_EYE = 2;
const SCOPE_SHARE = 4;

const SCOPE_FALLBACK: Record<number, string> = {
  [SCOPE_ASSESS_TRAIN]: '评估与训练数据',
  [SCOPE_EYE]: '影像与眼动数据',
  [SCOPE_SHARE]: '向转介机构共享',
};
const RECORD_STATUS_FALLBACK: Record<string, string> = {
  '1': '有效',
  '2': '已撤回',
  '3': '已过期',
  '4': '已变更',
};
const RECORD_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
  '3': 'orange',
  '4': 'brown',
};
const SIGN_TYPE_LABELS: Record<string, string> = {
  '1': '电子签署',
  '2': '纸质扫描',
};
const SIGN_TYPE_OPTIONS = [
  { label: '电子签署', value: '1' },
  { label: '纸质扫描', value: '2' },
];

const route = useRoute();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:consent:add'));
const canWithdraw = computed(() => hasPerm('focus:consent:withdraw'));

const refreshKey = ref(0);
const consentTypeDict = ref<DictDataItem[]>([]);
const recordStatusDict = ref<DictDataItem[]>([]);

const consentTypeSelectOptions = computed(() =>
  toOptions(consentTypeDict.value),
);
const recordStatusSelectOptions = computed(() =>
  toOptions(recordStatusDict.value),
);

function consentTypeText(value?: string) {
  return dictLabel(consentTypeDict.value, value) || value || '-';
}
function recordStatusText(value?: string) {
  return (
    dictLabel(recordStatusDict.value, value) ||
    RECORD_STATUS_FALLBACK[value ?? ''] ||
    value ||
    '-'
  );
}
function scopeText(row: FocusConsentRecord | FocusConsentValid) {
  if (row.scopeLabels && row.scopeLabels.length > 0) {
    return row.scopeLabels.join('、');
  }
  const scope = row.scope ?? 0;
  const labels = Object.entries(SCOPE_FALLBACK)
    .filter(([bit]) => (scope & Number(bit)) === Number(bit))
    .map(([, label]) => label);
  return labels.length > 0 ? labels.join('、') : '-';
}
function signTypeText(value?: string) {
  return SIGN_TYPE_LABELS[value ?? ''] || value || '-';
}

function queryText(key: string) {
  const value = route.query[key];
  return typeof value === 'string' && value.length > 0 ? value : undefined;
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童姓名' },
      defaultValue: queryText('childName'),
      fieldName: 'childName',
      label: '儿童姓名',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入同意编号' },
      defaultValue: queryText('consentNo'),
      fieldName: 'consentNo',
      label: '同意编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: consentTypeSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'consentType',
      label: '同意类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: recordStatusSelectOptions.value,
        placeholder: '全部',
      },
      defaultValue: queryText('status'),
      fieldName: 'status',
      label: '记录状态',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'consentNo', title: '同意编号', width: 140 },
    { field: 'childName', title: '儿童姓名', width: 120 },
    { field: 'childNo', title: '儿童编号', width: 120 },
    {
      field: 'consentType',
      slots: { default: 'consentType' },
      title: '同意类型',
      width: 100,
    },
    {
      field: 'scope',
      slots: { default: 'scope' },
      minWidth: 200,
      title: '同意范围',
    },
    { field: 'signerName', title: '签署人', width: 110 },
    { field: 'signerRelation', title: '与儿童关系', width: 100 },
    {
      field: 'signType',
      slots: { default: 'signType' },
      title: '签署方式',
      width: 100,
    },
    { field: 'signTime', title: '签署时间', width: 160 },
    {
      field: 'expireDate',
      slots: { default: 'expireDate' },
      title: '有效期至',
      width: 170,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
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
      query: async ({ page }, formValues) =>
        await getFocusConsentListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadDicts() {
  const [typeDict, statusDict] = await Promise.all([
    getDictsApi('focus_consent_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_consent_record_status').catch((): DictDataItem[] => []),
  ]);
  consentTypeDict.value = typeDict;
  recordStatusDict.value = statusDict;
}

/* ===== 签署知情同意 ===== */
const signOpen = ref(false);
const signSubmitting = ref(false);
const childLoading = ref(false);
const childOptions = ref<{ label: string; value: number | string }[]>([]);
const validConsent = ref<FocusConsentValid | null>(null);
const validLoading = ref(false);

const scopeFlags = reactive({
  assessTrain: false,
  eye: false,
  share: false,
});

const signForm = reactive<{
  attachmentId?: number | string;
  childId?: number | string;
  consentType?: string;
  expireDate?: string;
  remark: string;
  signerName: string;
  signerRelation: string;
  signTime?: string;
  signType: string;
}>({
  attachmentId: '',
  childId: undefined,
  consentType: undefined,
  expireDate: undefined,
  remark: '',
  signTime: undefined,
  signerName: '',
  signerRelation: '',
  signType: '1',
});

const selectedScope = computed(() => {
  let scope = 0;
  if (scopeFlags.assessTrain) scope += SCOPE_ASSESS_TRAIN;
  if (scopeFlags.eye) scope += SCOPE_EYE;
  if (scopeFlags.share) scope += SCOPE_SHARE;
  return scope;
});

const validAlertText = computed(() => {
  const valid = validConsent.value;
  if (!valid) return '';
  return `该儿童当前已有有效同意 ${valid.consentNo ?? ''}（有效期至 ${valid.expireDate ?? '-'}，范围：${scopeText(valid)}）。本次签署生效后，原有效记录将自动置为「已变更」。`;
});

function disabledExpireDate(current: any) {
  if (!current) return false;
  const day = dayjs(current);
  const today = dayjs().startOf('day');
  const max = (signForm.signTime ? dayjs(signForm.signTime) : dayjs()).add(
    12,
    'month',
  );
  return day.isBefore(today) || day.isAfter(max.endOf('day'));
}

async function loadChildren() {
  childLoading.value = true;
  try {
    const res = await getFocusChildListApi(
      { currentPage: 1, pageSize: 50 },
      {},
    );
    childOptions.value = (res.items as FocusChild[])
      .filter((c) => c.status !== '0' && c.status !== '4')
      .map((c) => ({
        label: `${c.name ?? ''}（${c.childNo ?? '-'}）`,
        value: c.id,
      }));
  } catch {
    childOptions.value = [];
  } finally {
    childLoading.value = false;
  }
}

async function loadValidConsent(childId?: number | string) {
  validConsent.value = null;
  if (!childId) return;
  validLoading.value = true;
  try {
    validConsent.value = await getFocusConsentValidApi(childId);
  } catch {
    validConsent.value = null;
  } finally {
    validLoading.value = false;
  }
}

function resetSignForm() {
  signForm.attachmentId = '';
  signForm.childId = undefined;
  signForm.consentType = undefined;
  signForm.expireDate = undefined;
  signForm.remark = '';
  signForm.signTime = undefined;
  signForm.signerName = '';
  signForm.signerRelation = '';
  signForm.signType = '1';
  scopeFlags.assessTrain = false;
  scopeFlags.eye = false;
  scopeFlags.share = false;
  validConsent.value = null;
}

async function openSign() {
  resetSignForm();
  signOpen.value = true;
  await Promise.all([loadDicts(), loadChildren()]);
}

function onChildChange() {
  loadValidConsent(signForm.childId);
}

async function submitSign() {
  if (!signForm.childId) {
    message.warning('请选择儿童');
    return;
  }
  if (selectedScope.value <= 0) {
    message.warning('请至少勾选一项同意内容（需由监护人逐项单独确认）');
    return;
  }
  if (!signForm.signerName.trim()) {
    message.warning('请填写签署人姓名');
    return;
  }
  if (!signForm.expireDate) {
    message.warning('请选择有效期至');
    return;
  }
  if (!SIGN_TYPE_OPTIONS.some((o) => o.value === signForm.signType)) {
    message.warning('请选择签署方式');
    return;
  }
  const attachmentText = String(signForm.attachmentId ?? '').trim();
  if (attachmentText && !/^\d+$/.test(attachmentText)) {
    message.warning('附件ID必须为数字（纸质扫描件附件ID）');
    return;
  }
  const payload: FocusConsentSignForm = {
    attachmentId: attachmentText || undefined,
    childId: signForm.childId,
    consentType: signForm.consentType || undefined,
    expireDate: signForm.expireDate,
    remark: signForm.remark.trim() || undefined,
    scope: selectedScope.value,
    signerName: signForm.signerName.trim(),
    signerRelation: signForm.signerRelation.trim() || undefined,
    signTime: signForm.signTime || undefined,
    signType: signForm.signType,
  };
  signSubmitting.value = true;
  try {
    await signFocusConsentApi(payload);
    message.success('签署成功，知情同意已生效');
    signOpen.value = false;
    refreshKey.value++;
  } finally {
    signSubmitting.value = false;
  }
}

/* ===== 撤回知情同意 ===== */
const withdrawOpen = ref(false);
const withdrawSubmitting = ref(false);
const withdrawRow = ref<FocusConsentRecord>();
const withdrawReason = ref('');

function openWithdraw(row: FocusConsentRecord) {
  withdrawRow.value = row;
  withdrawReason.value = '';
  withdrawOpen.value = true;
}

async function submitWithdraw() {
  const row = withdrawRow.value;
  if (!row) return;
  const reason = withdrawReason.value.trim();
  if (!reason) {
    message.warning('请填写撤回原因');
    return;
  }
  withdrawSubmitting.value = true;
  try {
    await withdrawFocusConsentApi(row.id, reason);
    message.success('已撤回，撤回即时生效');
    withdrawOpen.value = false;
    refreshKey.value++;
  } finally {
    withdrawSubmitting.value = false;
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
      <Button v-if="canAdd" type="primary" @click="openSign"> 签署同意 </Button>
    </template>

    <template #consentType="{ row }">
      {{ consentTypeText(row.consentType) }}
    </template>
    <template #scope="{ row }">{{ scopeText(row) }}</template>
    <template #signType="{ row }">{{ signTypeText(row.signType) }}</template>
    <template #expireDate="{ row }">
      <span>{{ row.expireDate || '-' }}</span>
      <Tag v-if="row.expiringSoon" class="ml-1" color="orange">即将到期</Tag>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="recordStatusText(row.status)"
        :tone="RECORD_STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <Button
        v-if="canWithdraw && row.status === '1'"
        danger
        size="small"
        type="link"
        @click="openWithdraw(row)"
      >
        撤回
      </Button>
      <span v-else>—</span>
    </template>
  </BaseSearchTablePage>

  <!-- 签署知情同意弹窗 -->
  <Modal
    v-model:open="signOpen"
    :confirm-loading="signSubmitting"
    ok-text="确认签署"
    title="签署知情同意"
    width="720px"
    @ok="submitSign"
  >
    <Alert
      class="mb-3"
      message="请由监护人逐项单独勾选同意内容（默认均不勾选）；「影像与眼动数据」不得默认勾选，未勾选的同意项将无法使用对应功能。"
      show-icon
      type="warning"
    />
    <Alert
      v-if="validAlertText"
      class="mb-3"
      :message="validAlertText"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="signForm.childId"
            :loading="childLoading || validLoading"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童（仅展示非作废/非归档档案）"
            show-search
            @change="onChildChange"
          />
        </FormItem>
        <FormItem label="同意类型">
          <Select
            v-model:value="signForm.consentType"
            allow-clear
            :options="consentTypeSelectOptions"
            placeholder="留空自动识别"
          />
        </FormItem>
        <FormItem label="同意书模板版本">
          <Input disabled placeholder="留空自动取最新模板版本" />
        </FormItem>
      </div>

      <FormItem label="同意范围（逐项单独勾选）" required>
        <div class="flex flex-col gap-2">
          <Checkbox v-model:checked="scopeFlags.assessTrain">
            评估与训练数据（评估记录、训练计划与场次、观察记录等基础数据）
          </Checkbox>
          <Checkbox v-model:checked="scopeFlags.eye">
            影像与眼动数据（照片、音视频、眼动轨迹等）
            <Tag class="ml-1" color="red">需单独同意</Tag>
          </Checkbox>
          <Checkbox v-model:checked="scopeFlags.share">
            向转介机构共享（跨机构转介时共享必要资料）
          </Checkbox>
        </div>
      </FormItem>

      <div class="base-form-grid-4">
        <FormItem label="签署人姓名" required>
          <Input
            v-model:value="signForm.signerName"
            :maxlength="50"
            placeholder="监护人姓名"
          />
        </FormItem>
        <FormItem label="与儿童关系">
          <Input
            v-model:value="signForm.signerRelation"
            :maxlength="20"
            placeholder="如：父亲 / 母亲"
          />
        </FormItem>
        <FormItem label="签署方式" required>
          <Select
            v-model:value="signForm.signType"
            :options="SIGN_TYPE_OPTIONS"
            placeholder="请选择签署方式"
          />
        </FormItem>
        <FormItem label="签署时间">
          <DatePicker
            v-model:value="signForm.signTime"
            class="w-full"
            placeholder="默认当前时间"
            show-time
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <FormItem label="有效期至" required>
          <DatePicker
            v-model:value="signForm.expireDate"
            class="w-full"
            :disabled-date="disabledExpireDate"
            placeholder="不得早于今天且不超过 12 个月"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem label="纸质扫描件附件ID">
          <Input
            v-model:value="signForm.attachmentId"
            :maxlength="30"
            placeholder="可选：附件ID（数字）"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="signForm.remark"
            :maxlength="500"
            placeholder="可选，最多 500 字"
            :rows="2"
            show-count
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 撤回知情同意弹窗 -->
  <Modal
    v-model:open="withdrawOpen"
    :confirm-loading="withdrawSubmitting"
    ok-text="确认撤回"
    :ok-button-props="{ danger: true }"
    title="撤回知情同意"
    width="520px"
    @ok="submitWithdraw"
  >
    <Alert
      class="mb-3"
      message="撤回即时生效：撤回后教师端将无法对该儿童新增评估/训练数据（已有记录保留可查），撤回时间与原因将留痕。"
      show-icon
      type="warning"
    />
    <p v-if="withdrawRow" class="mb-3 text-sm text-gray-600">
      同意编号：{{ withdrawRow.consentNo }}；儿童：{{
        withdrawRow.childName || '-'
      }}；范围：{{ scopeText(withdrawRow) }}
    </p>
    <Form layout="vertical">
      <FormItem label="撤回原因" required>
        <Textarea
          v-model:value="withdrawReason"
          :maxlength="200"
          placeholder="请填写撤回原因（如：监护人书面申请撤回）"
          :rows="3"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>
</template>
