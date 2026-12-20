<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FlowNotifyItem } from '#/api/flowable';

import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import { getMyNotifyListApi, markNotifyReadApi } from '#/api/flowable';
import { refreshFlowMenuBadges } from '#/store/flow-badge';

import { useFlowUserNames } from '../userNames';

defineOptions({ name: 'FlowNotifyMy' });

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
          { label: '未读', value: '0' },
          { label: '已读', value: '1' },
        ],
        placeholder: '请选择阅读状态',
      },
      fieldName: 'readFlag',
      label: '阅读状态',
    },
  ],
  showCollapseButton: false,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'processName',
      minWidth: 160,
      slots: { default: 'name' },
      title: '流程名称',
    },
    { field: 'businessKey', title: '业务单号', width: 150 },
    { field: 'nodeName', title: '待办节点', width: 130 },
    {
      field: 'sender',
      slots: { default: 'sender' },
      title: '催办人',
      width: 110,
    },
    { field: 'content', minWidth: 160, title: '催办内容' },
    { field: 'createTime', title: '催办时间', width: 170 },
    {
      field: 'readFlag',
      slots: { default: 'state' },
      title: '状态',
      width: 90,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        // 我的消息:仅当前登录人接收的催办通知
        await getMyNotifyListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function openInstance(row: FlowNotifyItem) {
  if (row.readFlag === '0') {
    // 标记已读失败不阻断进入详情(列表返回时会重新查询)
    try {
      await markNotifyReadApi([row.id]);
      void refreshFlowMenuBadges();
    } catch {
      // ignore
    }
  }
  router.push({
    path: '/myflow/task-detail',
    query: { instanceId: row.instanceId },
  });
}
</script>

<template>
  <BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">
    <template #name="{ row }">
      <Button size="small" type="link" @click="openInstance(row)">
        {{ row.processName }}
      </Button>
    </template>
    <template #sender="{ row }">
      {{ userNameOf(row.sender) || row.sender || '—' }}
    </template>
    <template #state="{ row }">
      <BaseStatusTag
        :text="row.readFlag === '1' ? '已读' : '未读'"
        :tone="row.readFlag === '1' ? undefined : 'red'"
      />
    </template>
  </BaseSearchTablePage>
</template>
