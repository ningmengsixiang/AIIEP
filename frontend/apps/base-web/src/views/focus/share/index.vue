<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusDataAccessLogRecord,
  FocusEvalReferenceRecord,
  FocusShareGrantDetail,
  FocusShareGrantRecord,
} from '#/api/focus/share';

import { computed, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Drawer,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Table,
  Tabs,
  Textarea,
} from 'ant-design-vue';

import {
  confirmFocusShareGrantApi,
  createFocusEvalRefApi,
  getFocusEvalRefListApi,
  getFocusShareGrantDetailApi,
  getFocusShareGrantListApi,
  reassessFocusEvalRefApi,
  renewFocusShareGrantApi,
  revokeFocusShareGrantApi,
} from '#/api/focus/share';

defineOptions({ name: 'FocusShareIndex' });

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}

const activeTab = ref('grant');
const grantRefreshKey = ref(0);
const refRefreshKey = ref(0);
const grantPageKey = computed(() => `grant-${grantRefreshKey.value}`);
const refPageKey = computed(() => `ref-${refRefreshKey.value}`);

const STATUS_LABELS: Record<string, string> = {
  '1': '有效',
  '2': '已撤销',
  '3': '已过期',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
  '3': 'amber',
};
const SCOPE_LABELS: Record<string, string> = {
  '1': '报告摘要',
  '2': '报告全文',
  '3': '评估',
  '4': '计划',
};
const REF_STATUS_LABELS: Record<string, string> = {
  '1': '有效',
  '2': '已失效',
};
const REF_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
};
const SCOPE_KEY_LABELS: Record<string, string> = {
  detail: '详情查看',
  '1': '报告摘要',
  '2': '报告全文',
  '3': '评估数据',
  '4': '计划数据',
};

function fmt(v?: string) {
  if (!v) return '—';
  return String(v).replace('T', ' ').slice(0, 19);
}

/* ==================== 共享授权 ==================== */
const grantStatusOptions = Object.entries(STATUS_LABELS).map(([value, label]) => ({ label, value }));
const grantFormOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '如 SG-2612-0001' },
      fieldName: 'grantNo',
      label: '授权编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '转出（我授权）', value: 'out' },
          { label: '转入（我接收）', value: 'in' },
        ],
        placeholder: '全部',
      },
      fieldName: 'direction',
      label: '方向',
    },
    {
      component: 'Select',
      componentProps: { allowClear: true, options: grantStatusOptions, placeholder: '全部' },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [{ label: '7 天内到期', value: '1' }],
        placeholder: '全部',
      },
      fieldName: 'expiring',
      label: '到期提醒',
    },
  ],
  submitOnEnter: true,
}));

const grantGridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'grantNo', title: '授权编号', width: 118 },
    { field: 'direction', slots: { default: 'direction' }, title: '方向', width: 70 },
    { field: 'childName', title: '儿童（脱敏）', width: 86 },
    { field: 'parties', slots: { default: 'parties' }, title: '授权机构 → 接收机构', width: 184 },
    { field: 'scopes', slots: { default: 'scopes' }, title: '共享范围', width: 140 },
    { field: 'expireAt', title: '到期时间', width: 145 },
    { field: 'receiverConfirmedAt', slots: { default: 'confirmed' }, title: '接收确认', width: 84 },
    { field: 'renewCount', title: '续期', width: 54 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 76 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 232 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusShareGrantListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

const detailOpen = ref(false);
const detailLoading = ref(false);
const detail = ref<FocusShareGrantDetail | null>(null);

async function openDetail(row: FocusShareGrantRecord) {
  detailOpen.value = true;
  detailLoading.value = true;
  detail.value = null;
  try {
    detail.value = await getFocusShareGrantDetailApi(row.id);
  } finally {
    detailLoading.value = false;
  }
}

async function handleConfirm(row: FocusShareGrantRecord) {
  Modal.confirm({
    title: '确认接收共享授权',
    content: `确认接收 ${row.grantNo ?? ''}？确认后将在授权范围与期限内可读取共享数据，所有访问均留痕。`,
    okText: '确认接收',
    onOk: async () => {
      await confirmFocusShareGrantApi(row.id, { reason: '接收机构确认接收' });
      message.success('已确认接收');
      grantRefreshKey.value += 1;
    },
  });
}

const renewOpen = ref(false);
const renewSubmitting = ref(false);
const renewTarget = ref<FocusShareGrantRecord | null>(null);
const renewForm = reactive({ additionalDays: 7, reason: '' });

function openRenew(row: FocusShareGrantRecord) {
  renewTarget.value = row;
  renewForm.additionalDays = 7;
  renewForm.reason = '';
  renewOpen.value = true;
}

async function submitRenew() {
  if (!renewTarget.value) return;
  if (!renewForm.additionalDays || renewForm.additionalDays < 1) {
    message.warning('请填写续期天数（1–30 天）');
    return;
  }
  renewSubmitting.value = true;
  try {
    const res = await renewFocusShareGrantApi(renewTarget.value.id, {
      additionalDays: Number(renewForm.additionalDays),
      reason: renewForm.reason.trim() || undefined,
    });
    message.success(`续期成功，新到期时间：${fmt(res.expireAt)}`);
    renewOpen.value = false;
    grantRefreshKey.value += 1;
  } finally {
    renewSubmitting.value = false;
  }
}

const revokeOpen = ref(false);
const revokeSubmitting = ref(false);
const revokeTarget = ref<FocusShareGrantRecord | null>(null);
const revokeReason = ref('');

function openRevoke(row: FocusShareGrantRecord) {
  revokeTarget.value = row;
  revokeReason.value = '';
  revokeOpen.value = true;
}

async function submitRevoke() {
  if (!revokeTarget.value) return;
  if (!revokeReason.value.trim()) {
    message.warning('撤回原因必填');
    return;
  }
  revokeSubmitting.value = true;
  try {
    await revokeFocusShareGrantApi(revokeTarget.value.id, { reason: revokeReason.value.trim() });
    message.success('授权已撤回，关联评估复用引用已同步失效');
    revokeOpen.value = false;
    grantRefreshKey.value += 1;
  } finally {
    revokeSubmitting.value = false;
  }
}

const logOpen = ref(false);
const logLoading = ref(false);
const logRows = ref<FocusDataAccessLogRecord[]>([]);
const logTitle = ref('访问日志');

async function openLogs(row: FocusShareGrantRecord) {
  logTitle.value = `访问日志 · ${row.grantNo ?? row.id}`;
  logOpen.value = true;
  logLoading.value = true;
  logRows.value = [];
  try {
    const d = await getFocusShareGrantDetailApi(row.id);
    logRows.value = d.accessLogs ?? [];
  } finally {
    logLoading.value = false;
  }
}

const logColumns = [
  { dataIndex: 'accessTime', key: 'accessTime', title: '访问时间', width: 165, customRender: ({ text }: any) => fmt(text) },
  { dataIndex: 'userName', key: 'userName', title: '访问人', width: 100, customRender: ({ text, record }: any) => text || record.userId || '—' },
  { dataIndex: 'scopeKey', key: 'scopeKey', title: '数据范围', width: 90, customRender: ({ text }: any) => SCOPE_KEY_LABELS[text] ?? text ?? '—' },
  { dataIndex: 'accessDesc', key: 'accessDesc', title: '访问说明' },
];

/* ==================== 评估复用 ==================== */
const refFormOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '如 ER-2612-0001' },
      fieldName: 'refNo',
      label: '复用编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: Object.entries(REF_STATUS_LABELS).map(([value, label]) => ({ label, value })),
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '未复评', value: '0' },
          { label: '已复评', value: '1' },
        ],
        placeholder: '全部',
      },
      fieldName: 'isReassessment',
      label: '复评',
    },
  ],
  submitOnEnter: true,
}));

const refGridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'refNo', title: '复用编号', width: 118 },
    { field: 'parties', slots: { default: 'parties' }, title: '来源机构 → 接收机构', width: 184 },
    { field: 'sourceAssessmentNo', title: '原评估编号', width: 118 },
    { field: 'sourceDate', title: '原评估日期', width: 108 },
    { field: 'purpose', title: '复用用途', width: 150, showOverflow: true },
    { field: 'isReassessment', slots: { default: 'reassessed' }, title: '复评', width: 110 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 76 },
    { field: 'createTime', title: '引用时间', width: 145 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 108 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusEvalRefListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

const refCreateOpen = ref(false);
const refCreateSubmitting = ref(false);
const refCreateForm = reactive({
  grantId: '',
  sourceAssessmentId: '',
  purpose: '',
});

function openRefCreate() {
  refCreateForm.grantId = '';
  refCreateForm.sourceAssessmentId = '';
  refCreateForm.purpose = '';
  refCreateOpen.value = true;
}

async function submitRefCreate() {
  if (!refCreateForm.grantId.trim() || !refCreateForm.sourceAssessmentId.trim()) {
    message.warning('请填写共享授权 ID 与来源评估 ID');
    return;
  }
  refCreateSubmitting.value = true;
  try {
    const res = await createFocusEvalRefApi({
      grantId: refCreateForm.grantId.trim(),
      sourceAssessmentId: refCreateForm.sourceAssessmentId.trim(),
      purpose: refCreateForm.purpose.trim() || undefined,
    });
    message.success(`评估复用快照已生成：${res.refNo ?? res.id}`);
    refCreateOpen.value = false;
    refRefreshKey.value += 1;
  } finally {
    refCreateSubmitting.value = false;
  }
}

const reassessOpen = ref(false);
const reassessSubmitting = ref(false);
const reassessTarget = ref<FocusEvalReferenceRecord | null>(null);
const reassessPurpose = ref('');

function openReassess(row: FocusEvalReferenceRecord) {
  reassessTarget.value = row;
  reassessPurpose.value = '';
  reassessOpen.value = true;
}

async function submitReassess() {
  if (!reassessTarget.value) return;
  reassessSubmitting.value = true;
  try {
    const res = await reassessFocusEvalRefApi(reassessTarget.value.id, {
      purpose: reassessPurpose.value.trim() || undefined,
    });
    message.success(`已创建复评评估：${res.newAssessmentNo ?? res.newAssessmentId ?? ''}`);
    reassessOpen.value = false;
    refRefreshKey.value += 1;
  } finally {
    reassessSubmitting.value = false;
  }
}
</script>

<template>
  <div class="p-4">
    <Tabs v-model:active-key="activeTab" type="card">
      <Tabs.TabPane key="grant" tab="共享授权">
        <BaseSearchTablePage
          :key="grantPageKey"
          :form-options="grantFormOptions"
          :grid-options="grantGridOptions"
        >
          <template #actions>
            <span class="text-xs text-gray-500">
              SG 编号 · 有效期 1–30 天 · 续期总跨度 ≤ 30 天 · 撤回立即生效并失效评估引用
            </span>
          </template>

          <template #direction="{ row }">
            <BaseStatusTag
              :text="row.direction === 'out' ? '转出' : (row.direction === 'platform' ? '平台' : '转入')"
              :tone="row.direction === 'out' ? 'blue' : 'purple'"
            />
          </template>
          <template #parties="{ row }">
            <div class="text-xs leading-5">
              <div>{{ row.fromTenantName || row.fromTenantId }}</div>
              <div class="text-gray-400">↓ {{ row.toTenantName || row.toTenantId }}</div>
            </div>
          </template>
          <template #scopes="{ row }">
            {{ (row.scopes ?? []).map((s: string) => SCOPE_LABELS[s] ?? s).join('、') || '—' }}
          </template>
          <template #confirmed="{ row }">
            <BaseStatusTag
              :text="row.receiverConfirmedAt ? '已确认' : '待确认'"
              :tone="row.receiverConfirmedAt ? 'green' : 'amber'"
            />
          </template>
          <template #status="{ row }">
            <BaseStatusTag
              :text="STATUS_LABELS[row.status] ?? row.status"
              :tone="STATUS_TONE[row.status] ?? 'blue'"
            />
          </template>
          <template #action="{ row }">
            <div class="flex flex-wrap items-center gap-1">
              <Button size="small" type="link" @click="openDetail(row)">详情</Button>
              <Button
                v-if="row.canConfirm && hasPerm('focus:shareGrant:confirm')"
                size="small"
                type="link"
                @click="handleConfirm(row)"
              >
                确认接收
              </Button>
              <Button
                v-if="row.canRenew && hasPerm('focus:shareGrant:renew')"
                size="small"
                type="link"
                @click="openRenew(row)"
              >
                续期
              </Button>
              <Button
                v-if="row.canRevoke && hasPerm('focus:shareGrant:revoke')"
                danger
                size="small"
                type="link"
                @click="openRevoke(row)"
              >
                撤回
              </Button>
              <Button
                v-if="hasPerm('focus:shareGrant:accessLog')"
                size="small"
                type="link"
                @click="openLogs(row)"
              >
                访问日志
              </Button>
            </div>
          </template>
        </BaseSearchTablePage>
      </Tabs.TabPane>

      <Tabs.TabPane key="evalRef" tab="评估复用">
        <BaseSearchTablePage
          :key="refPageKey"
          :form-options="refFormOptions"
          :grid-options="refGridOptions"
        >
          <template #actions>
            <div class="flex items-center gap-3">
              <span class="text-xs text-gray-500">
                ER 编号 · 不可变快照 · 引用已完成评估 · 复评新建 is_reassessment=1 的评估
              </span>
              <Button
                v-if="hasPerm('focus:evalRef:add')"
                type="primary"
                @click="openRefCreate"
              >
                新增复用引用
              </Button>
            </div>
          </template>

          <template #parties="{ row }">
            <div class="text-xs leading-5">
              <div>{{ row.sourceTenantName || row.sourceTenantId }}</div>
              <div class="text-gray-400">↓ {{ row.toTenantName || row.toTenantId }}</div>
            </div>
          </template>
          <template #reassessed="{ row }">
            <BaseStatusTag
              :text="row.isReassessment === '1' ? '已复评' : '未复评'"
              :tone="row.isReassessment === '1' ? 'teal' : 'blue'"
            />
          </template>
          <template #status="{ row }">
            <BaseStatusTag
              :text="REF_STATUS_LABELS[row.status] ?? row.status"
              :tone="REF_STATUS_TONE[row.status] ?? 'blue'"
            />
          </template>
          <template #action="{ row }">
            <Button
              v-if="row.status === '1' && hasPerm('focus:evalRef:reassessment')"
              size="small"
              type="link"
              @click="openReassess(row)"
            >
              发起复评
            </Button>
            <span v-else class="text-xs text-gray-400">—</span>
          </template>
        </BaseSearchTablePage>
      </Tabs.TabPane>
    </Tabs>

    <Drawer v-model:open="detailOpen" :title="`共享授权详情 · ${detail?.grantNo ?? ''}`" width="720">
      <div v-if="detail" class="space-y-4">
        <div class="grid grid-cols-2 gap-2 text-sm">
          <div><span class="text-gray-500">授权编号：</span>{{ detail.grantNo }}</div>
          <div><span class="text-gray-500">状态：</span>{{ STATUS_LABELS[detail.status ?? ''] ?? detail.status }}</div>
          <div><span class="text-gray-500">儿童（脱敏）：</span>{{ detail.childName || '—' }}</div>
          <div><span class="text-gray-500">共享期限：</span>{{ detail.shareDays }} 天</div>
          <div><span class="text-gray-500">授权机构：</span>{{ detail.fromTenantName || detail.fromTenantId }}</div>
          <div><span class="text-gray-500">接收机构：</span>{{ detail.toTenantName || detail.toTenantId }}</div>
          <div><span class="text-gray-500">开始时间：</span>{{ fmt(detail.startTime) }}</div>
          <div><span class="text-gray-500">到期时间：</span>{{ fmt(detail.expireAt) }}</div>
          <div><span class="text-gray-500">接收确认：</span>{{ detail.receiverConfirmedAt ? fmt(detail.receiverConfirmedAt) : '待确认' }}</div>
          <div><span class="text-gray-500">续期次数：</span>{{ detail.renewCount ?? 0 }}（最近 {{ fmt(detail.lastRenewAt) }}）</div>
          <div class="col-span-2"><span class="text-gray-500">共享范围：</span>{{ (detail.scopes ?? []).map((s: string) => SCOPE_LABELS[s] ?? s).join('、') || '—' }}</div>
          <div class="col-span-2"><span class="text-gray-500">用途：</span>{{ detail.purpose || '—' }}</div>
          <div v-if="detail.revokeReason" class="col-span-2"><span class="text-gray-500">撤回原因：</span>{{ detail.revokeReason }}</div>
        </div>

        <div>
          <div class="mb-2 font-medium">访问日志（按时间倒序）</div>
          <Table
            :columns="logColumns"
            :data-source="detail.accessLogs ?? []"
            :pagination="false"
            :scroll="{ y: 200 }"
            row-key="id"
            size="small"
          />
        </div>

        <div>
          <div class="mb-2 font-medium">评估复用引用（{{ detail.evalRefs?.length ?? 0 }}）</div>
          <div v-if="(detail.evalRefs ?? []).length === 0" class="text-sm text-gray-400">暂无评估复用引用</div>
          <div v-for="r in detail.evalRefs ?? []" :key="r.id" class="mb-1 rounded border px-3 py-2 text-xs">
            {{ r.refNo }} · 原评估 {{ r.sourceAssessmentNo }} · {{ REF_STATUS_LABELS[r.status ?? ''] ?? r.status }}
            <span v-if="r.isReassessment === '1'"> · 已复评（新评估 ID {{ r.newAssessmentId }}）</span>
          </div>
        </div>
      </div>
      <div v-else class="py-10 text-center text-gray-400">加载中…</div>
    </Drawer>

    <Drawer v-model:open="logOpen" :title="logTitle" width="620">
      <Table
        :columns="logColumns"
        :data-source="logRows"
        :loading="logLoading"
        :pagination="false"
        row-key="id"
        size="small"
      />
    </Drawer>

    <Modal
      v-model:open="renewOpen"
      :confirm-loading="renewSubmitting"
      ok-text="确认续期"
      title="共享授权续期"
      width="520px"
      @ok="submitRenew"
    >
      <Alert
        class="mb-3"
        message="续期由授权方发起并视为家长再次确认；续期后总跨度不得超过 30 天。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="延长天数（1–30，且总跨度 ≤ 30 天）" required>
          <InputNumber v-model:value="renewForm.additionalDays" :max="30" :min="1" class="w-full" />
        </FormItem>
        <FormItem label="续期说明（可选）">
          <Textarea v-model:value="renewForm.reason" :maxlength="200" :rows="2" placeholder="续期原因" />
        </FormItem>
      </Form>
    </Modal>

    <Modal
      v-model:open="revokeOpen"
      :confirm-loading="revokeSubmitting"
      ok-text="确认撤回"
      ok-type="danger"
      title="撤回共享授权"
      width="520px"
      @ok="submitRevoke"
    >
      <Alert
        class="mb-3"
        message="撤回立即生效：接收机构不可再读取共享数据，关联评估复用引用自动失效并通知接收方。"
        show-icon
        type="warning"
      />
      <Form layout="vertical">
        <FormItem label="撤回原因（必填）" required>
          <Textarea v-model:value="revokeReason" :maxlength="300" :rows="3" placeholder="请填写撤回原因" />
        </FormItem>
      </Form>
    </Modal>

    <Modal
      v-model:open="refCreateOpen"
      :confirm-loading="refCreateSubmitting"
      ok-text="生成复用快照"
      title="新增评估复用引用"
      width="600px"
      @ok="submitRefCreate"
    >
      <Alert
        class="mb-3"
        message="需共享授权有效且已确认接收、范围包含「评估」，来源评估须属于授权机构与同一儿童且已完成（status=3）。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="共享授权 ID" required>
          <Input v-model:value="refCreateForm.grantId" placeholder="有效且已确认接收的共享授权 ID" />
        </FormItem>
        <FormItem label="来源评估 ID" required>
          <Input v-model:value="refCreateForm.sourceAssessmentId" placeholder="来源机构已完成的评估 ID" />
        </FormItem>
        <FormItem label="复用用途">
          <Textarea v-model:value="refCreateForm.purpose" :maxlength="200" :rows="2" placeholder="如：接收机构复评参考" />
        </FormItem>
      </Form>
    </Modal>

    <Modal
      v-model:open="reassessOpen"
      :confirm-loading="reassessSubmitting"
      ok-text="发起复评"
      title="基于评估复用快照发起复评"
      width="540px"
      @ok="submitReassess"
    >
      <Alert
        class="mb-3"
        message="将在接收机构新建一条复评评估（is_reassessment=1、source_eval_ref_id 指向当前复用引用），原快照保持不变。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="复评目的 / 说明">
          <Textarea v-model:value="reassessPurpose" :maxlength="300" :rows="3" placeholder="如：入园后 3 个月复评" />
        </FormItem>
      </Form>
    </Modal>
  </div>
</template>
