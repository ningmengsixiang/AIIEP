<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusAuditLog } from '#/api/focus/audit';

import { ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  message,
  Modal,
} from 'ant-design-vue';

import {
  getFocusAuditDetailApi,
  getFocusAuditListApi,
} from '#/api/focus/audit';

defineOptions({ name: 'FocusAudit' });

const MODULE_LABELS: Record<string, string> = {
  ai: 'AI 辅助',
  assessment: '评估',
  audit: '审计',
  child: '儿童档案',
  config: '配置',
  consent: '知情同意',
  grant: '跨机构授权',
  meeting: '会议',
  observation: '观察记录',
  org: '机构',
  parent: '家长端',
  plan: '计划',
  referral: '转介安置',
  report: '报告',
  rescue: '救助',
  review: '阶段评量',
  serviceLog: '救助服务记录',
  settlement: '月度结算',
  tenant: '租户',
  training: '训练',
};

const ACTION_LABELS: Record<string, string> = {
  add: '新增',
  adopt: 'AI 采纳',
  archive: '归档',
  audit_query: '审计查询',
  calibrate: '校准阈值',
  attendance: '考勤登记',
  start: '开始训练',
  finish: '完成训练',
  abort: '中止训练',
  sync: '离线补传',
  correct: '更正申请',
  cancel: '取消',
  close: '结案',
  complete: '完成',
  disable: '停用',
  edit: '修改',
  expire: '到期失效',
  export: '导出',
  generate: '生成',
  grant: '授权',
  invalidate: '作废',
  pause: '暂停',
  plan_suggest: 'AI 计划建议',
  qa: 'AI 政策问答',
  report_suggest: 'AI 报告解读',
  read_cross: '跨机构读取',
  remove: '删除',
  resolve: '目标变更确认',
  resume: '恢复在训',
  review: '审核',
  revise: '修订',
  revoke: '撤销授权',
  scope_denied: '越权拦截',
  sign: '签发',
  status: '状态变更',
  submit: '提交',
  tenant_init: '租户初始化',
  view_field: '查看明文',
  withdraw: '撤回同意',
};

const ACTION_TONES: Record<string, BaseTone> = {
  add: 'green',
  adopt: 'purple',
  archive: 'teal',
  attendance: 'teal',
  start: 'blue',
  finish: 'green',
  abort: 'red',
  sync: 'teal',
  correct: 'amber',
  audit_query: 'brown',
  calibrate: 'teal',
  cancel: 'red',
  close: 'amber',
  complete: 'green',
  disable: 'orange',
  edit: 'blue',
  expire: 'orange',
  export: 'purple',
  generate: 'green',
  grant: 'orange',
  invalidate: 'red',
  pause: 'orange',
  plan_suggest: 'purple',
  qa: 'purple',
  read_cross: 'rose',
  remove: 'red',
  report_suggest: 'purple',
  resolve: 'purple',
  resume: 'green',
  review: 'blue',
  revise: 'amber',
  revoke: 'red',
  scope_denied: 'red',
  sign: 'teal',
  status: 'orange',
  submit: 'green',
  tenant_init: 'magenta',
  view_field: 'amber',
  withdraw: 'red',
};

const ACTION_OPTIONS = Object.entries(ACTION_LABELS).map(([value, label]) => ({
  label,
  value,
}));
const MODULE_OPTIONS = Object.entries(MODULE_LABELS).map(([value, label]) => ({
  label,
  value,
}));

function actionLabel(action?: string) {
  return ACTION_LABELS[action ?? ''] ?? action ?? '—';
}

function actionTone(action?: string): BaseTone {
  return ACTION_TONES[action ?? ''] ?? 'blue';
}

function moduleLabel(module?: string) {
  return MODULE_LABELS[module ?? ''] ?? module ?? '—';
}

function prettyJson(text?: string) {
  if (!text) {
    return '—';
  }
  try {
    return JSON.stringify(JSON.parse(text), null, 2);
  } catch {
    return text;
  }
}

const modalOpen = ref(false);
const current = ref<FocusAuditLog>();

async function openDetail(row: FocusAuditLog) {
  current.value = row;
  modalOpen.value = true;
  try {
    const detail = await getFocusAuditDetailApi(row.id);
    if (detail) {
      current.value = detail;
    }
  } catch {
    message.warning('详情加载失败，已显示列表中的摘要');
  }
}

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: ACTION_OPTIONS,
        placeholder: '请选择动作（如：导出）',
      },
      fieldName: 'action',
      label: '动作',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: MODULE_OPTIONS,
        placeholder: '请选择模块',
      },
      fieldName: 'module',
      label: '模块',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入操作人' },
      fieldName: 'userName',
      label: '操作人',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '对象类型（如 org_profile）' },
      fieldName: 'objType',
      label: '对象类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '成功', value: '1' },
          { label: '失败', value: '0' },
        ],
        placeholder: '请选择结果',
      },
      fieldName: 'result',
      label: '结果',
    },
    {
      component: 'RangePicker',
      componentProps: {
        showTime: true,
        valueFormat: 'YYYY-MM-DD HH:mm:ss',
      },
      fieldName: 'opTimeRange',
      label: '操作时间',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'opTime', title: '操作时间', width: 170 },
    { field: 'userName', title: '操作人', width: 110 },
    { field: 'roleName', title: '角色', width: 150 },
    {
      field: 'module',
      slots: { default: 'module' },
      title: '模块',
      width: 110,
    },
    {
      field: 'action',
      slots: { default: 'action' },
      title: '动作',
      width: 110,
    },
    { field: 'objType', title: '对象类型', width: 120 },
    { field: 'objName', title: '对象名称', minWidth: 140 },
    { field: 'objId', title: '对象 ID', width: 110 },
    {
      field: 'result',
      slots: { default: 'result' },
      title: '结果',
      width: 80,
    },
    { field: 'ip', title: 'IP', width: 120 },
    {
      field: 'detail',
      fixed: 'right',
      slots: { default: 'detail' },
      title: '操作',
      width: 80,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusAuditListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};
</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #module="{ row }">
      {{ moduleLabel(row.module) }}
    </template>
    <template #action="{ row }">
      <BaseStatusTag
        :text="actionLabel(row.action)"
        :tone="actionTone(row.action)"
      />
    </template>
    <template #result="{ row }">
      <BaseStatusTag
        :text="row.result === '1' ? '成功' : '失败'"
        :tone="row.result === '1' ? 'green' : 'red'"
      />
    </template>
    <template #detail="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">详情</Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :footer="null"
    title="审计日志详情"
    wrap-class-name="base-modal-md"
  >
    <Descriptions :column="2" bordered size="small">
      <DescriptionsItem label="操作人">
        {{ current?.userName ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="角色">
        {{ current?.roleName ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="模块">
        {{ moduleLabel(current?.module) }}
      </DescriptionsItem>
      <DescriptionsItem label="动作">
        {{ actionLabel(current?.action) }}
      </DescriptionsItem>
      <DescriptionsItem label="对象类型">
        {{ current?.objType ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="对象 ID">
        {{ current?.objId ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="对象名称">
        {{ current?.objName ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="结果">
        <BaseStatusTag
          :text="current?.result === '1' ? '成功' : '失败'"
          :tone="current?.result === '1' ? 'green' : 'red'"
        />
      </DescriptionsItem>
      <DescriptionsItem label="IP">
        {{ current?.ip ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作时间">
        {{ current?.opTime ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem v-if="current?.errorMsg" label="失败原因" :span="2">
        {{ current.errorMsg }}
      </DescriptionsItem>
    </Descriptions>
    <div class="mt-4">
      <div class="mb-1 text-sm font-medium">变更前摘要</div>
      <pre class="base-code-block">{{ prettyJson(current?.beforeJson) }}</pre>
    </div>
    <div class="mt-4">
      <div class="mb-1 text-sm font-medium">变更后摘要</div>
      <pre class="base-code-block">{{ prettyJson(current?.afterJson) }}</pre>
    </div>
  </Modal>
</template>

<style scoped>
.base-code-block {
  max-height: 200px;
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
