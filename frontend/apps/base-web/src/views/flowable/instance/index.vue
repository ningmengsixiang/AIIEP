<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FlowInstance } from '#/api/flowable';

import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import { getInstanceListApi } from '#/api/flowable';

import { useFlowUserNames } from '../userNames';

defineOptions({ name: 'FlowInstance' });

const router = useRouter();
const { nameOf: userNameOf } = useFlowUserNames();

const formOptions: VbenFormProps = {
  collapsed: false,
  schema: [
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '运行中', value: false },
          { label: '已结束', value: true },
        ],
        placeholder: '请选择状态',
      },
      fieldName: 'finished',
      label: '状态',
    },
  ],
  showCollapseButton: false,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'processDefinitionName',
      minWidth: 160,
      slots: { default: 'name' },
      title: '流程名称',
    },
    { field: 'businessKey', title: '业务单号', width: 150 },
    { field: 'processDefinitionVersion', title: '版本', width: 70 },
    {
      field: 'startUserId',
      slots: { default: 'startUser' },
      title: '发起人',
      width: 110,
    },
    { field: 'startTime', title: '发起时间', width: 170 },
    {
      field: 'endTime',
      slots: { default: 'state' },
      title: '状态',
      width: 130,
    },
    { field: 'deleteReason', minWidth: 120, title: '备注' },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getInstanceListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function openInstance(row: FlowInstance) {
  router.push({ path: '/myflow/task-detail', query: { instanceId: row.id } });
}

/** 运行中显示当前流程节点(并行节点以「、」连接),结束/终止显示终态 */
function stateText(row: FlowInstance) {
  if (row.endTime) {
    return row.deleteReason ? '已终止' : '已结束';
  }
  return row.currentNodeName || '运行中';
}
</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #name="{ row }">
      <Button size="small" type="link" @click="openInstance(row)">
        {{ row.processDefinitionName }}
      </Button>
    </template>
    <template #startUser="{ row }">
      {{ userNameOf(row.startUserId) || '—' }}
    </template>
    <template #state="{ row }">
      <BaseStatusTag
        :text="stateText(row)"
        :tone="row.endTime ? undefined : 'blue'"
      />
    </template>
  </BaseSearchTablePage>
</template>
