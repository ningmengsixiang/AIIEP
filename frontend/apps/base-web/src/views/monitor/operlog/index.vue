<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOperLog } from '#/api/system-admin';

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
  cleanOperLogApi,
  deleteOperLogApi,
  getOperLogListApi,
} from '#/api/system-admin';

defineOptions({ name: 'MonitorOperlog' });

const refreshKey = ref(0);
const modalOpen = ref(false);
const current = ref<SysOperLog>();

const BUSINESS_TYPES: Record<number, string> = {
  0: '其它',
  1: '新增',
  2: '修改',
  3: '删除',
  4: '授权',
  5: '导出',
  6: '导入',
  7: '强退',
  8: '生成代码',
  9: '清空数据',
};

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入操作模块' },
      fieldName: 'title',
      label: '操作模块',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入操作人员' },
      fieldName: 'operName',
      label: '操作人员',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: Object.entries(BUSINESS_TYPES).map(([value, label]) => ({
          label,
          value: Number(value),
        })),
        placeholder: '请选择类型',
      },
      fieldName: 'businessType',
      label: '操作类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '成功', value: 0 },
          { label: '失败', value: 1 },
        ],
        placeholder: '请选择状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'title',
      slots: { default: 'title' },
      title: '操作模块',
      width: 150,
    },
    {
      field: 'businessType',
      slots: { default: 'businessType' },
      title: '操作类型',
      width: 100,
    },
    { field: 'requestMethod', title: '请求方式', width: 100 },
    { field: 'operName', title: '操作人员', width: 110 },
    { field: 'operIp', title: '操作IP', width: 130 },
    { field: 'operLocation', title: '操作地点', width: 130 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    { field: 'costTime', title: '耗时(ms)', width: 100 },
    { field: 'operTime', title: '操作时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 90 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getOperLogListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function openDetail(row: SysOperLog) {
  current.value = row;
  modalOpen.value = true;
}

function removeLog(row: SysOperLog) {
  Modal.confirm({
    content: '确认删除该操作日志?',
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteOperLogApi([row.operId]);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除日志',
  });
}

function cleanLogs() {
  Modal.confirm({
    content: '确认清空全部操作日志?此操作不可恢复',
    okText: '清空',
    okType: 'danger',
    onOk: async () => {
      await cleanOperLogApi();
      message.success('已清空');
      refreshKey.value++;
    },
    title: '清空日志',
  });
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button danger @click="cleanLogs">清空日志</Button>
    </template>
    <template #title="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">
        {{ row.title }}
      </Button>
    </template>
    <template #businessType="{ row }">
      {{ BUSINESS_TYPES[row.businessType] ?? '其它' }}
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.status === 0 ? '成功' : '失败'"
        :tone="row.status === 0 ? 'green' : 'red'"
      />
    </template>
    <template #action="{ row }">
      <Button danger size="small" type="link" @click="removeLog(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :footer="null"
    title="操作日志详情"
    wrap-class-name="base-modal-md"
  >
    <Descriptions :column="2" bordered size="small">
      <DescriptionsItem label="操作模块">
        {{ current?.title ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作类型">
        {{ BUSINESS_TYPES[current?.businessType ?? 0] ?? '其它' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作人员">
        {{ current?.operName ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作时间">
        {{ current?.operTime ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="请求方式">
        {{ current?.requestMethod ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="耗时">
        {{ current?.costTime ?? 0 }} ms
      </DescriptionsItem>
      <DescriptionsItem label="操作IP">
        {{ current?.operIp ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作地点">
        {{ current?.operLocation ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="请求地址" :span="2">
        {{ current?.operUrl ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="方法名称" :span="2">
        {{ current?.method ?? '—' }}
      </DescriptionsItem>
      <DescriptionsItem label="操作状态" :span="2">
        <BaseStatusTag
          :text="current?.status === 0 ? '成功' : '失败'"
          :tone="current?.status === 0 ? 'green' : 'red'"
        />
      </DescriptionsItem>
    </Descriptions>
    <div class="mt-4">
      <div class="mb-1 text-sm font-medium">请求参数</div>
      <pre class="base-code-block">{{ current?.operParam || '—' }}</pre>
    </div>
    <div class="mt-4">
      <div class="mb-1 text-sm font-medium">返回结果</div>
      <pre class="base-code-block">{{ current?.jsonResult || '—' }}</pre>
    </div>
    <div v-if="current?.errorMsg" class="mt-4">
      <div class="mb-1 text-sm font-medium text-red-500">异常信息</div>
      <pre class="base-code-block">{{ current.errorMsg }}</pre>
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
