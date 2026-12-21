<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type {
  FocusReferralCompleteForm,
  FocusReferralForm,
  FocusReferralRecord,
} from '#/api/focus/referral';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';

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
  InputNumber,
  message,
  Modal,
  Select,
  Tag,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  addFocusReferralApi,
  cancelFocusReferralApi,
  completeFocusReferralApi,
  getFocusReferralListApi,
  updateFocusReferralApi,
} from '#/api/focus/referral';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusReferralList' });

const DIRECTION_FALLBACK: Record<string, string> = {
  '1': '转入',
  '2': '转出',
};
const STATUS_FALLBACK: Record<string, string> = {
  '1': '已登记',
  '2': '已完成',
  '3': '已取消',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '1': 'blue',
  '2': 'green',
  '3': 'red',
};
const PLACEMENT_FALLBACK: Record<string, string> = {
  '1': '随班就读',
  '2': '特教学校',
  '3': '送教上门',
  '4': '康复机构',
  '5': '其他',
};
const MATERIAL_PLACEHOLDER =
  'JSON 数组，如：["诊断证明", "评估报告"]（留空表示暂无材料清单）';

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:referral:add'));
const canEdit = computed(() => hasPerm('focus:referral:edit'));
const canComplete = computed(() => hasPerm('focus:referral:complete'));

const refreshKey = ref(0);
const directionDict = ref<DictDataItem[]>([]);
const statusDict = ref<DictDataItem[]>([]);
const placementDict = ref<DictDataItem[]>([]);

const directionSelectOptions = computed(() => toOptions(directionDict.value));
const statusSelectOptions = computed(() => toOptions(statusDict.value));
const placementSelectOptions = computed(() => toOptions(placementDict.value));

function dictText(
  dict: DictDataItem[],
  fallback: Record<string, string>,
  value?: string,
) {
  if (!value) return '-';
  if (dict.length > 0) return dictLabel(dict, value);
  return fallback[value] ?? value;
}
function directionText(value?: string) {
  return dictText(directionDict.value, DIRECTION_FALLBACK, value);
}
function statusText(value?: string) {
  return dictText(statusDict.value, STATUS_FALLBACK, value);
}
function placementText(value?: string) {
  return dictText(placementDict.value, PLACEMENT_FALLBACK, value);
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童姓名' },
      fieldName: 'childName',
      label: '儿童姓名',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入转介编号' },
      fieldName: 'referralNo',
      label: '转介编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: directionSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'direction',
      label: '转介方向',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: placementSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'placementType',
      label: '安置方式',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: statusSelectOptions.value,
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
    { field: 'referralNo', title: '转介编号', width: 140 },
    { field: 'childName', title: '儿童姓名', width: 120 },
    { field: 'childNo', title: '儿童编号', width: 120 },
    {
      field: 'direction',
      slots: { default: 'direction' },
      title: '方向',
      width: 80,
    },
    { field: 'fromOrg', title: '来源机构', minWidth: 150 },
    { field: 'toOrg', title: '去向机构', minWidth: 150 },
    {
      field: 'placementType',
      slots: { default: 'placementType' },
      title: '安置方式',
      width: 100,
    },
    { field: 'referralTime', title: '转介时间', width: 160 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'grantNo', title: '关联授权编号', width: 140 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 190,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusReferralListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadDicts() {
  const [direction, status, placement] = await Promise.all([
    getDictsApi('focus_referral_direction').catch((): DictDataItem[] => []),
    getDictsApi('focus_referral_status').catch((): DictDataItem[] => []),
    getDictsApi('focus_placement_type').catch((): DictDataItem[] => []),
  ]);
  directionDict.value = direction;
  statusDict.value = status;
  placementDict.value = placement;
}

/* ===== 儿童下拉（仅展示非作废/非归档档案） ===== */
const childLoading = ref(false);
const childOptions = ref<{ label: string; value: number | string }[]>([]);

async function loadChildren(row?: FocusReferralRecord) {
  childLoading.value = true;
  try {
    const res = await getFocusChildListApi(
      { currentPage: 1, pageSize: 50 },
      {},
    );
    const options = (res.items as FocusChild[])
      .filter((c) => c.status !== '0' && c.status !== '4')
      .map((c) => ({
        label: `${c.name ?? ''}（${c.childNo ?? '-'}）`,
        value: c.id,
      }));
    if (
      row?.childId &&
      !options.some((o) => String(o.value) === String(row.childId))
    ) {
      options.unshift({
        label: `${row.childName ?? ''}（${row.childNo ?? '-'}）`,
        value: row.childId,
      });
    }
    childOptions.value = options;
  } catch {
    childOptions.value = [];
  } finally {
    childLoading.value = false;
  }
}

/* ===== 登记 / 修改转介 ===== */
interface ReferralFormState {
  childId?: number | string;
  direction: string;
  fromOrg: string;
  id?: number | string;
  materialsJson: string;
  placementType?: string;
  reason: string;
  referralTime?: string;
  toOrg: string;
}

const formOpen = ref(false);
const formSubmitting = ref(false);
const isEdit = computed(() => Boolean(formState.id));
const formState = reactive<ReferralFormState>({
  childId: undefined,
  direction: '2',
  fromOrg: '',
  id: undefined,
  materialsJson: '',
  placementType: undefined,
  reason: '',
  referralTime: undefined,
  toOrg: '',
});

function resetFormState() {
  formState.childId = undefined;
  formState.direction = '2';
  formState.fromOrg = '';
  formState.id = undefined;
  formState.materialsJson = '';
  formState.placementType = undefined;
  formState.reason = '';
  formState.referralTime = undefined;
  formState.toOrg = '';
}

async function openAdd() {
  resetFormState();
  formOpen.value = true;
  await loadChildren();
}

async function openEdit(row: FocusReferralRecord) {
  resetFormState();
  formState.id = row.id;
  formState.childId = row.childId;
  formState.direction = row.direction ?? '2';
  formState.fromOrg = row.fromOrg ?? '';
  formState.toOrg = row.toOrg ?? '';
  formState.placementType = row.placementType || undefined;
  formState.reason = row.reason ?? '';
  formState.materialsJson = row.materialsJson ?? '';
  formState.referralTime = row.referralTime || undefined;
  formOpen.value = true;
  await loadChildren(row);
}

async function submitForm() {
  if (!formState.childId) {
    message.warning('请选择儿童');
    return;
  }
  const direction = formState.direction;
  if (direction !== '1' && direction !== '2') {
    message.warning('请选择转介方向');
    return;
  }
  const fromOrg = formState.fromOrg.trim();
  const toOrg = formState.toOrg.trim();
  if (direction === '2' && !toOrg) {
    message.warning('转出转介须填写去向机构');
    return;
  }
  if (direction === '1' && !fromOrg) {
    message.warning('转入转介须填写来源机构');
    return;
  }
  const materials = formState.materialsJson.trim();
  if (materials) {
    try {
      const parsed = JSON.parse(materials);
      if (!Array.isArray(parsed)) {
        message.warning('转介材料清单须为 JSON 数组，如 ["诊断证明"]');
        return;
      }
    } catch {
      message.warning('转介材料清单须为合法 JSON 数组，如 ["诊断证明"]');
      return;
    }
  }
  const payload: FocusReferralForm = {
    childId: formState.childId,
    direction,
    fromOrg: fromOrg || undefined,
    materialsJson: materials || undefined,
    placementType: formState.placementType || undefined,
    reason: formState.reason.trim() || undefined,
    referralTime: formState.referralTime || undefined,
    toOrg: toOrg || undefined,
  };
  if (formState.id) {
    payload.id = formState.id;
  }
  formSubmitting.value = true;
  try {
    if (formState.id) {
      await updateFocusReferralApi(payload);
      message.success('转介信息已保存');
    } else {
      await addFocusReferralApi(payload);
      message.success('转介已登记');
    }
    formOpen.value = false;
    refreshKey.value++;
  } finally {
    formSubmitting.value = false;
  }
}

/* ===== 完成转介（转出可同步创建跨机构只读授权） ===== */
interface CompleteFlags {
  assessment: boolean;
  plan: boolean;
  report: boolean;
  summary: boolean;
}

const completeOpen = ref(false);
const completeSubmitting = ref(false);
const completeRow = ref<FocusReferralRecord>();
const completeFlags = reactive<CompleteFlags>({
  assessment: false,
  plan: false,
  report: false,
  summary: false,
});
const completeForm = reactive<{
  createGrant: boolean;
  days: number;
  grantReason: string;
  toTenantId: string;
}>({
  createGrant: false,
  days: 7,
  grantReason: '',
  toTenantId: '',
});
const canSyncGrant = computed(() => completeRow.value?.direction === '2');
const completeScopes = computed(() => {
  let scope = 0;
  if (completeFlags.summary) scope += 1;
  if (completeFlags.assessment) scope += 2;
  if (completeFlags.plan) scope += 4;
  if (completeFlags.report) scope += 8;
  return scope;
});

function resetCompleteForm() {
  completeForm.createGrant = false;
  completeForm.days = 7;
  completeForm.grantReason = '';
  completeForm.toTenantId = '';
  completeFlags.assessment = false;
  completeFlags.plan = false;
  completeFlags.report = false;
  completeFlags.summary = false;
}

function openComplete(row: FocusReferralRecord) {
  completeRow.value = row;
  resetCompleteForm();
  completeOpen.value = true;
}

async function submitComplete() {
  const row = completeRow.value;
  if (!row) return;
  const body: FocusReferralCompleteForm = { createGrant: false };
  if (completeForm.createGrant) {
    if (!canSyncGrant.value) {
      message.warning('仅转出转介可同时创建跨机构授权');
      return;
    }
    const toTenantId = completeForm.toTenantId.trim();
    if (!toTenantId) {
      message.warning('请填写接收机构租户编号');
      return;
    }
    if (completeScopes.value <= 0) {
      message.warning('请至少勾选一项授权范围');
      return;
    }
    if (!completeForm.days || completeForm.days < 1 || completeForm.days > 30) {
      message.warning('授权天数须在 1–30 天之间');
      return;
    }
    body.createGrant = true;
    body.days = completeForm.days;
    body.grantReason = completeForm.grantReason.trim() || undefined;
    body.scopes = completeScopes.value;
    body.toTenantId = toTenantId;
  }
  completeSubmitting.value = true;
  try {
    const grantId = await completeFocusReferralApi(row.id, body);
    message.success(
      grantId
        ? `转介已完成，并已创建跨机构授权（ID：${grantId}）`
        : '转介已完成',
    );
    completeOpen.value = false;
    refreshKey.value++;
  } finally {
    completeSubmitting.value = false;
  }
}

/* ===== 取消转介 ===== */
const cancelOpen = ref(false);
const cancelSubmitting = ref(false);
const cancelRow = ref<FocusReferralRecord>();
const cancelReason = ref('');

function openCancel(row: FocusReferralRecord) {
  cancelRow.value = row;
  cancelReason.value = '';
  cancelOpen.value = true;
}

async function submitCancel() {
  const row = cancelRow.value;
  if (!row) return;
  const reason = cancelReason.value.trim();
  if (!reason) {
    message.warning('请填写取消原因');
    return;
  }
  cancelSubmitting.value = true;
  try {
    await cancelFocusReferralApi(row.id, reason);
    message.success('转介已取消');
    cancelOpen.value = false;
    refreshKey.value++;
  } finally {
    cancelSubmitting.value = false;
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
      <Button v-if="canAdd" type="primary" @click="openAdd"> 登记转介 </Button>
    </template>

    <template #direction="{ row }">
      <Tag :color="row.direction === '1' ? 'blue' : 'orange'">
        {{ directionText(row.direction) }}
      </Tag>
    </template>
    <template #placementType="{ row }">
      {{ placementText(row.placementType) }}
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <template v-if="row.status === '1'">
        <Button v-if="canEdit" size="small" type="link" @click="openEdit(row)">
          编辑
        </Button>
        <Button
          v-if="canComplete"
          size="small"
          type="link"
          @click="openComplete(row)"
        >
          完成
        </Button>
        <Button
          v-if="canComplete"
          danger
          size="small"
          type="link"
          @click="openCancel(row)"
        >
          取消
        </Button>
      </template>
      <span v-else>—</span>
    </template>
  </BaseSearchTablePage>

  <!-- 登记 / 修改转介弹窗 -->
  <Modal
    v-model:open="formOpen"
    :confirm-loading="formSubmitting"
    :ok-text="isEdit ? '保存修改' : '确认登记'"
    :title="isEdit ? '修改转介（仅已登记状态可改）' : '登记转介与安置'"
    width="720px"
    @ok="submitForm"
  >
    <Alert
      class="mb-3"
      message="转介登记与安置变更将留痕（操作人、时间、前后快照）；仅「已登记」状态的转介可修改、完成或取消。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="formState.childId"
            :disabled="isEdit"
            :loading="childLoading"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童（仅展示非作废/非归档档案）"
            show-search
          />
        </FormItem>
        <FormItem label="转介方向" required>
          <Select
            v-model:value="formState.direction"
            :options="directionSelectOptions"
            placeholder="请选择方向"
          />
        </FormItem>
        <FormItem label="安置方式">
          <Select
            v-model:value="formState.placementType"
            allow-clear
            :options="placementSelectOptions"
            placeholder="请选择安置方式"
          />
        </FormItem>
        <FormItem label="来源机构">
          <Input
            v-model:value="formState.fromOrg"
            :maxlength="100"
            placeholder="转入必填：转出机构名称"
          />
        </FormItem>
        <FormItem label="去向机构">
          <Input
            v-model:value="formState.toOrg"
            :maxlength="100"
            placeholder="转出必填：接收机构名称"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="转介时间">
          <DatePicker
            v-model:value="formState.referralTime"
            class="w-full"
            placeholder="默认当前时间"
            show-time
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="转介原因 / 说明">
          <Textarea
            v-model:value="formState.reason"
            :maxlength="500"
            placeholder="可选，最多 500 字"
            :rows="3"
            show-count
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="转介材料清单（JSON 数组）">
          <Textarea
            v-model:value="formState.materialsJson"
            :maxlength="2000"
            :placeholder="MATERIAL_PLACEHOLDER"
            :rows="2"
            show-count
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 完成转介弹窗 -->
  <Modal
    v-model:open="completeOpen"
    :confirm-loading="completeSubmitting"
    ok-text="确认完成"
    title="完成转介"
    width="680px"
    @ok="submitComplete"
  >
    <Alert
      class="mb-3"
      :message="
        canSyncGrant
          ? '转出转介完成时可同步创建跨机构只读授权（最长 30 天），须监护人已签署覆盖「向转介机构共享」的有效知情同意，且仅机构管理员可创建。'
          : '转入转介完成仅更新状态为已完成，不创建跨机构授权。'
      "
      show-icon
      type="info"
    />
    <p v-if="completeRow" class="mb-3 text-sm text-gray-600">
      转介编号：{{ completeRow.referralNo }}；儿童：{{
        completeRow.childName || '-'
      }}；去向机构：{{ completeRow.toOrg || '-' }}
    </p>
    <Form layout="vertical">
      <FormItem v-if="canSyncGrant">
        <Checkbox v-model:checked="completeForm.createGrant">
          同时创建跨机构只读授权
        </Checkbox>
      </FormItem>
      <template v-if="canSyncGrant && completeForm.createGrant">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="接收机构租户编号" required>
            <Input
              v-model:value="completeForm.toTenantId"
              :maxlength="20"
              placeholder="如 196016"
            />
          </FormItem>
          <FormItem label="授权天数" required>
            <InputNumber
              v-model:value="completeForm.days"
              class="w-full"
              :max="30"
              :min="1"
              placeholder="1–30"
            />
          </FormItem>
          <FormItem
            class="base-col-span-full"
            label="授权范围（逐项单独勾选）"
            required
          >
            <div class="flex flex-col gap-2">
              <Checkbox v-model:checked="completeFlags.summary">
                档案摘要（儿童基础信息，不含证件号/联系方式）
              </Checkbox>
              <Checkbox v-model:checked="completeFlags.assessment">
                评估（评估记录摘要）
              </Checkbox>
              <Checkbox v-model:checked="completeFlags.plan">
                计划（IEP 计划列表）
              </Checkbox>
              <Checkbox v-model:checked="completeFlags.report">
                报告（报告列表）
              </Checkbox>
            </div>
          </FormItem>
          <FormItem class="base-col-span-full" label="授权原因">
            <Input
              v-model:value="completeForm.grantReason"
              :maxlength="200"
              placeholder="可选，留空沿用转介原因（最多 200 字）"
            />
          </FormItem>
        </div>
      </template>
    </Form>
  </Modal>

  <!-- 取消转介弹窗 -->
  <Modal
    v-model:open="cancelOpen"
    :confirm-loading="cancelSubmitting"
    ok-text="确认取消"
    :ok-button-props="{ danger: true }"
    title="取消转介"
    width="520px"
    @ok="submitCancel"
  >
    <Alert
      class="mb-3"
      message="取消后该转介不可再编辑或完成；取消原因与操作人将写入审计留痕。"
      show-icon
      type="warning"
    />
    <p v-if="cancelRow" class="mb-3 text-sm text-gray-600">
      转介编号：{{ cancelRow.referralNo }}；儿童：{{
        cancelRow.childName || '-'
      }}
    </p>
    <Form layout="vertical">
      <FormItem label="取消原因" required>
        <Textarea
          v-model:value="cancelReason"
          :maxlength="500"
          placeholder="请填写取消原因"
          :rows="3"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>
</template>
