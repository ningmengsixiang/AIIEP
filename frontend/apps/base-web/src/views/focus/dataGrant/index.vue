<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type {
  FocusDataGrantCreateForm,
  FocusDataGrantRecord,
  FocusGrantRead,
} from '#/api/focus/dataGrant';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Checkbox,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  RadioButton,
  RadioGroup,
  Select,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  createFocusDataGrantApi,
  getFocusDataGrantReceivedListApi,
  getFocusDataGrantSentListApi,
  readFocusDataGrantApi,
  revokeFocusDataGrantApi,
} from '#/api/focus/dataGrant';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusDataGrantList' });

type ViewMode = 'received' | 'sent';

const STATUS_FALLBACK: Record<string, string> = {
  '1': '有效',
  '2': '已撤销',
  '3': '已过期',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
  '3': 'orange',
};
const SCOPE_LABELS: Record<number, string> = {
  1: '档案摘要',
  2: '评估',
  4: '计划',
  8: '报告',
};
const SCOPE_ORDER = [1, 2, 4, 8];

const route = useRoute();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:dataGrant:add'));
const canRevoke = computed(() => hasPerm('focus:dataGrant:revoke'));

function queryText(key: string) {
  const value = route.query[key];
  return typeof value === 'string' && value.length > 0 ? value : undefined;
}

const refreshKey = ref(0);
const viewMode = ref<ViewMode>(
  queryText('view') === 'received' ? 'received' : 'sent',
);
const pageKey = computed(() => `${refreshKey.value}-${viewMode.value}`);

const statusDict = ref<DictDataItem[]>([]);
const statusSelectOptions = computed(() => toOptions(statusDict.value));

function statusText(value?: string) {
  if (!value) return '-';
  if (statusDict.value.length > 0) return dictLabel(statusDict.value, value);
  return STATUS_FALLBACK[value] ?? value;
}
function tenantText(name?: string, id?: string) {
  if (!id) return '-';
  return name ? `${name}（${id}）` : id;
}
function bitsOf(row: FocusDataGrantRecord) {
  if (row.scopeBits && row.scopeBits.length > 0) {
    return row.scopeBits;
  }
  const scopes = row.scopes ?? 0;
  return SCOPE_ORDER.filter((bit) => (scopes & bit) === bit);
}
function scopeText(row: FocusDataGrantRecord) {
  const labels =
    row.scopeLabels && row.scopeLabels.length > 0
      ? row.scopeLabels
      : bitsOf(row)
          .map((bit) => SCOPE_LABELS[bit])
          .filter(Boolean);
  return labels.length > 0 ? labels.join('、') : '-';
}

function onModeChange() {
  refreshKey.value++;
}

const formOptions = computed<VbenFormProps>(() => {
  if (viewMode.value === 'received') {
    return {
      schema: [
        {
          component: 'Input',
          componentProps: { placeholder: '请输入授权编号' },
          defaultValue: queryText('grantNo'),
          fieldName: 'grantNo',
          label: '授权编号',
        },
        {
          component: 'Input',
          componentProps: { placeholder: '请输入儿童ID' },
          defaultValue: queryText('childId'),
          fieldName: 'childId',
          label: '儿童ID',
        },
        {
          component: 'Input',
          componentProps: { placeholder: '请输入授权机构租户编号' },
          fieldName: 'fromTenantId',
          label: '授权机构编号',
        },
      ],
      submitOnEnter: true,
    };
  }
  return {
    schema: [
      {
        component: 'Input',
        componentProps: { placeholder: '请输入儿童姓名' },
        fieldName: 'childName',
        label: '儿童姓名',
      },
      {
        component: 'Input',
        componentProps: { placeholder: '请输入授权编号' },
        defaultValue: queryText('grantNo'),
        fieldName: 'grantNo',
        label: '授权编号',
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
      {
        component: 'Input',
        componentProps: { placeholder: '请输入接收机构租户编号' },
        fieldName: 'toTenantId',
        label: '接收机构编号',
      },
    ],
    submitOnEnter: true,
  };
});

const gridOptions = computed<VxeTableGridOptions>(() => {
  if (viewMode.value === 'received') {
    return {
      columns: [
        { title: '序号', type: 'seq', width: 50 },
        { field: 'grantNo', title: '授权编号', width: 120 },
        { field: 'childName', title: '儿童姓名', width: 78 },
        { field: 'childNo', title: '儿童编号', width: 88 },
        {
          field: 'fromTenantId',
          slots: { default: 'fromTenant' },
          title: '授权机构',
          minWidth: 125,
        },
        {
          field: 'scopeLabels',
          slots: { default: 'scope' },
          title: '授权范围',
          minWidth: 125,
        },
        { field: 'expireTime', title: '到期时间', width: 120 },
        {
          field: 'status',
          slots: { default: 'status' },
          title: '状态',
          width: 82,
        },
        {
          fixed: 'right',
          slots: { default: 'action' },
          title: '操作',
          width: 75,
        },
      ],
      height: 'auto',
      keepSource: true,
      pagerConfig: {},
      proxyConfig: {
        ajax: {
          query: async ({ page }, formValues) =>
            await getFocusDataGrantReceivedListApi(page, formValues ?? {}),
        },
      },
      toolbarConfig: { custom: true, refresh: true, zoom: true },
    };
  }
  return {
    columns: [
      { title: '序号', type: 'seq', width: 50 },
      { field: 'grantNo', title: '授权编号', width: 118 },
      { field: 'childName', title: '儿童姓名', width: 78 },
      {
        field: 'toTenantId',
        slots: { default: 'toTenant' },
        title: '接收机构',
        minWidth: 120,
      },
      {
        field: 'scopeLabels',
        slots: { default: 'scope' },
        title: '授权范围',
        minWidth: 102,
      },
      { field: 'startTime', title: '开始时间', width: 112 },
      { field: 'expireTime', title: '到期时间', width: 112 },
      {
        field: 'status',
        slots: { default: 'status' },
        title: '状态',
        width: 82,
      },
      { field: 'reason', title: '授权原因', minWidth: 88 },
      {
        field: 'revokeReason',
        slots: { default: 'revoke' },
        title: '撤销信息',
        minWidth: 115,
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
          await getFocusDataGrantSentListApi(page, formValues ?? {}),
      },
    },
    toolbarConfig: { custom: true, refresh: true, zoom: true },
  };
});

async function loadDicts() {
  statusDict.value = await getDictsApi('focus_grant_status').catch(
    (): DictDataItem[] => [],
  );
}

/* ===== 儿童下拉（仅展示非作废/非归档档案） ===== */
const childLoading = ref(false);
const childOptions = ref<{ label: string; value: number | string }[]>([]);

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

/* ===== 新增授权 ===== */
interface CreateFlags {
  assessment: boolean;
  plan: boolean;
  report: boolean;
  summary: boolean;
}

interface CreateFormState {
  childId?: number | string;
  days: number;
  reason: string;
  toTenantId: string;
}

const createOpen = ref(false);
const createSubmitting = ref(false);
const createFlags = reactive<CreateFlags>({
  assessment: false,
  plan: false,
  report: false,
  summary: false,
});
const createForm = reactive<CreateFormState>({
  childId: undefined,
  days: 7,
  reason: '',
  toTenantId: '',
});
const selectedScopes = computed(() => {
  let scope = 0;
  if (createFlags.summary) scope += 1;
  if (createFlags.assessment) scope += 2;
  if (createFlags.plan) scope += 4;
  if (createFlags.report) scope += 8;
  return scope;
});

function resetCreateForm() {
  createForm.childId = undefined;
  createForm.days = 7;
  createForm.reason = '';
  createForm.toTenantId = '';
  createFlags.assessment = false;
  createFlags.plan = false;
  createFlags.report = false;
  createFlags.summary = false;
}

async function openCreate() {
  resetCreateForm();
  createOpen.value = true;
  await loadChildren();
}

async function submitCreate() {
  if (!createForm.childId) {
    message.warning('请选择儿童');
    return;
  }
  const toTenantId = createForm.toTenantId.trim();
  if (!toTenantId) {
    message.warning('请填写接收机构租户编号');
    return;
  }
  if (selectedScopes.value <= 0) {
    message.warning('请至少勾选一项授权范围');
    return;
  }
  if (!createForm.days || createForm.days < 1 || createForm.days > 30) {
    message.warning('授权天数须在 1–30 天之间');
    return;
  }
  const payload: FocusDataGrantCreateForm = {
    childId: createForm.childId,
    days: createForm.days,
    reason: createForm.reason.trim() || undefined,
    scopes: selectedScopes.value,
    toTenantId,
  };
  createSubmitting.value = true;
  try {
    await createFocusDataGrantApi(payload);
    message.success('跨机构只读授权已创建，自创建时刻起生效');
    createOpen.value = false;
    refreshKey.value++;
  } finally {
    createSubmitting.value = false;
  }
}

/* ===== 撤销授权 ===== */
const revokeOpen = ref(false);
const revokeSubmitting = ref(false);
const revokeRow = ref<FocusDataGrantRecord>();
const revokeReason = ref('');

function openRevoke(row: FocusDataGrantRecord) {
  revokeRow.value = row;
  revokeReason.value = '';
  revokeOpen.value = true;
}

async function submitRevoke() {
  const row = revokeRow.value;
  if (!row) return;
  const reason = revokeReason.value.trim();
  if (!reason) {
    message.warning('请填写撤销原因');
    return;
  }
  revokeSubmitting.value = true;
  try {
    await revokeFocusDataGrantApi(row.id, reason);
    message.success('授权已撤销，接收机构读取将立即被拒绝');
    revokeOpen.value = false;
    refreshKey.value++;
  } finally {
    revokeSubmitting.value = false;
  }
}

/* ===== 收到的授权：按范围跨租户只读查看 ===== */
interface ScopeReadItem {
  bit: number;
  data?: FocusGrantRead | null;
  error?: string;
  label: string;
}

const viewOpen = ref(false);
const viewLoading = ref(false);
const viewRow = ref<FocusDataGrantRecord>();
const readResults = ref<ScopeReadItem[]>([]);

async function fetchScope(
  childId: number | string,
  bit: number,
): Promise<ScopeReadItem> {
  const label = SCOPE_LABELS[bit] || String(bit);
  try {
    const data = await readFocusDataGrantApi(childId, bit);
    return { bit, data, label };
  } catch (error: any) {
    return {
      bit,
      error: error?.message ? String(error.message) : '读取被拒绝（授权无效）',
      label,
    };
  }
}

async function openView(row: FocusDataGrantRecord) {
  viewRow.value = row;
  readResults.value = [];
  viewOpen.value = true;
  if (!row.childId) {
    message.warning('授权记录缺少儿童ID，无法读取');
    return;
  }
  viewLoading.value = true;
  try {
    const childId = row.childId;
    readResults.value = await Promise.all(
      bitsOf(row).map((bit) => fetchScope(childId, bit)),
    );
  } finally {
    viewLoading.value = false;
  }
}

function prettyContent(item: ScopeReadItem) {
  const data = item.data;
  if (!data) return '—';
  let content: unknown;
  switch (item.bit) {
    case 1: {
      content = data.summary;
      break;
    }
    case 2: {
      content = data.assessments;
      break;
    }
    case 4: {
      content = data.plans;
      break;
    }
    default: {
      content = data.reports;
      break;
    }
  }
  if (content === null || content === undefined) return '（无数据）';
  if (Array.isArray(content) && content.length === 0) return '（暂无记录）';
  try {
    return JSON.stringify(content, null, 2);
  } catch {
    return String(content);
  }
}

onMounted(async () => {
  await loadDicts();
});
</script>

<template>
  <BaseSearchTablePage
    :key="pageKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <div class="flex items-center gap-3">
        <RadioGroup
          v-model:value="viewMode"
          button-style="solid"
          @change="onModeChange"
        >
          <RadioButton value="sent">发出的授权</RadioButton>
          <RadioButton value="received">收到的授权</RadioButton>
        </RadioGroup>
        <Button
          v-if="viewMode === 'sent' && canAdd"
          type="primary"
          @click="openCreate"
        >
          新增授权
        </Button>
      </div>
    </template>

    <template #toTenant="{ row }">
      {{ tenantText(row.toTenantName, row.toTenantId) }}
    </template>
    <template #fromTenant="{ row }">
      {{ tenantText(row.fromTenantName, row.fromTenantId) }}
    </template>
    <template #scope="{ row }">{{ scopeText(row) }}</template>
    <template #revoke="{ row }">
      <div v-if="row.revokeReason" class="dg-revoke">
        <span>{{ row.revokeReason }}</span>
        <span v-if="row.revokeTime" class="dg-revoke__time">
          {{ row.revokeTime.replace('T', ' ').slice(0, 10) }}<br />
          {{ row.revokeTime.replace('T', ' ').slice(11, 19) }}
        </span>
      </div>
      <template v-else>-</template>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <template v-if="viewMode === 'sent'">
        <Button
          v-if="canRevoke && row.status === '1'"
          danger
          size="small"
          type="link"
          @click="openRevoke(row)"
        >
          撤销
        </Button>
        <span v-else>—</span>
      </template>
      <Button v-else size="small" type="link" @click="openView(row)">
        查看
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 新增跨机构授权弹窗 -->
  <Modal
    v-model:open="createOpen"
    :confirm-loading="createSubmitting"
    ok-text="确认授权"
    title="新增跨机构只读授权"
    width="700px"
    @ok="submitCreate"
  >
    <Alert
      class="mb-3"
      message="创建与撤销仅机构管理员可操作；须监护人已签署覆盖「向转介机构共享」的有效知情同意（否则返回 40301/40302）。授权最长 30 天，同一儿童对同一接收机构同时只保留 1 条有效授权。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="createForm.childId"
            :loading="childLoading"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童（仅展示非作废/非归档档案）"
            show-search
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="接收机构租户编号" required>
          <Input
            v-model:value="createForm.toTenantId"
            :maxlength="20"
            placeholder="如 196016"
          />
        </FormItem>
        <FormItem label="授权天数" required>
          <InputNumber
            v-model:value="createForm.days"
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
            <Checkbox v-model:checked="createFlags.summary">
              档案摘要（儿童基础信息，不含证件号/联系方式）
            </Checkbox>
            <Checkbox v-model:checked="createFlags.assessment">
              评估（评估记录摘要）
            </Checkbox>
            <Checkbox v-model:checked="createFlags.plan">
              计划（IEP 计划列表）
            </Checkbox>
            <Checkbox v-model:checked="createFlags.report">
              报告（报告列表）
            </Checkbox>
          </div>
        </FormItem>
        <FormItem class="base-col-span-full" label="授权原因">
          <Textarea
            v-model:value="createForm.reason"
            :maxlength="200"
            placeholder="可选，最多 200 字（如：转介安置评估需要）"
            :rows="2"
            show-count
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 撤销授权弹窗 -->
  <Modal
    v-model:open="revokeOpen"
    :confirm-loading="revokeSubmitting"
    ok-text="确认撤销"
    :ok-button-props="{ danger: true }"
    title="撤销跨机构授权"
    width="520px"
    @ok="submitRevoke"
  >
    <Alert
      class="mb-3"
      message="撤销即时生效：接收机构将立即无法读取授权范围内的数据；撤销原因与撤销时间将留痕并写入审计。"
      show-icon
      type="warning"
    />
    <p v-if="revokeRow" class="mb-3 text-sm text-gray-600">
      授权编号：{{ revokeRow.grantNo }}；儿童：{{
        revokeRow.childName || '-'
      }}；接收机构：{{
        tenantText(revokeRow.toTenantName, revokeRow.toTenantId)
      }}
    </p>
    <Form layout="vertical">
      <FormItem label="撤销原因" required>
        <Textarea
          v-model:value="revokeReason"
          :maxlength="200"
          placeholder="请填写撤销原因（如：监护人撤回共享同意）"
          :rows="3"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 收到的授权：跨租户只读查看弹窗 -->
  <Modal
    v-model:open="viewOpen"
    :footer="null"
    title="跨机构只读数据（收到的授权）"
    width="860px"
  >
    <Alert
      class="mb-3"
      message="跨机构只读：每次读取都会写入读取审计（read_cross）；若授权已撤销/过期或监护人撤回「向转介机构共享」同意，读取将被拒绝（40304）。"
      show-icon
      type="info"
    />
    <p v-if="viewRow" class="mb-3 text-sm text-gray-600">
      授权编号：{{ viewRow.grantNo }}；儿童：{{ viewRow.childName || '-' }}（{{
        viewRow.childNo || '-'
      }}）；授权机构：{{
        tenantText(viewRow.fromTenantName, viewRow.fromTenantId)
      }}；到期时间：{{ viewRow.expireTime || '-' }}
    </p>
    <div v-if="viewLoading" class="py-6 text-center text-sm text-gray-500">
      正在按授权范围读取...
    </div>
    <template v-else>
      <div
        v-for="item in readResults"
        :key="item.bit"
        class="mb-3 rounded border border-gray-200 p-3"
      >
        <div class="mb-2 font-medium">
          {{ item.label }}（scope={{ item.bit }}）
        </div>
        <Alert v-if="item.error" :message="item.error" show-icon type="error" />
        <pre v-else class="grant-code-block">{{ prettyContent(item) }}</pre>
      </div>
    </template>
  </Modal>
</template>

<style scoped>
.dg-revoke {
  display: flex;
  flex-direction: column;
  gap: 1px;
  align-items: flex-start;
  font-size: 12px;
  line-height: 1.45;
  word-break: break-word;
}

.dg-revoke__time {
  font-size: 11px;
  line-height: 1.35;
  color: var(--base-muted);
  white-space: nowrap;
}

.grant-code-block {
  max-height: 240px;
  padding: 8px 12px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
  white-space: pre-wrap;
  background-color: rgb(0 0 0 / 4%);
  border-radius: 6px;
}
</style>
