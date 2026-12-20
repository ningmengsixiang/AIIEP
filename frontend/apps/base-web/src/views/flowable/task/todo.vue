<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FlowTask } from '#/api/flowable';
import type { UserPickerUser } from '#/api/system';

import { h, ref } from 'vue';
import { useRouter } from 'vue-router';

import { IconifyIcon } from '@vben/icons';

import { BaseSearchTablePage } from '@base/ui-kit';
import { Button } from 'ant-design-vue';

import { getTodoTaskListApi } from '#/api/flowable';
import UserPickerModal from '#/components/UserPickerModal.vue';

import { useFlowUserNames } from '../userNames';

defineOptions({ name: 'FlowTaskTodo' });

const router = useRouter();
const { nameOf: userNameOf } = useFlowUserNames();

const pageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const userPickerRef = ref<InstanceType<typeof UserPickerModal>>();

/** 发起人筛选选中登录账号(后端按流程变量 initiator 匹配),点击输入框换人 */
function onPickStartUser(users: UserPickerUser[]) {
  const user = users[0];
  if (!user?.userName) return;
  pageRef.value?.searchFormApi.setFieldValue('startUser', user.userName);
}

const formOptions: VbenFormProps = {
  collapsed: false,
  schema: [
    {
      component: 'Input',
      componentProps: {
        allowClear: true,
        placeholder: '请输入流程名称',
      },
      fieldName: 'processName',
      label: '流程名称',
    },
    {
      component: 'Input',
      componentProps: {
        class: 'cursor-pointer',
        placeholder: '点击选择发起人',
        readonly: true,
        onClick: () => userPickerRef.value?.show(),
      },
      fieldName: 'startUser',
      label: '发起人',
      // readonly 输入框不渲染 antd 自带清除图标,自绘清除按钮
      renderComponentContent: (values, api) =>
        values.startUser
          ? {
              suffix: () =>
                h(IconifyIcon, {
                  class:
                    'size-4 cursor-pointer text-[var(--base-neutral-400)] hover:text-[var(--base-neutral-500)]',
                  icon: 'lucide:x',
                  title: '清除',
                  onClick: (event: MouseEvent) => {
                    event.stopPropagation();
                    api.setFieldValue('startUser', undefined);
                  },
                }),
            }
          : {},
    },
    {
      component: 'Input',
      componentProps: {
        allowClear: true,
        placeholder: '请输入业务单号',
      },
      fieldName: 'businessKey',
      label: '业务单号',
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
      minWidth: 150,
      slots: { default: 'name' },
      title: '流程名称',
    },
    { field: 'name', minWidth: 110, title: '当前节点' },
    {
      field: 'businessKey',
      slots: { default: 'businessKey' },
      title: '业务单号',
      width: 150,
    },
    {
      field: 'startUserId',
      slots: { default: 'startUser' },
      title: '发起人',
      width: 100,
    },
    {
      field: 'assignee',
      slots: { default: 'assignee' },
      title: '办理人',
      width: 140,
    },
    { field: 'createTime', title: '到达时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 90 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getTodoTaskListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function openTask(row: FlowTask) {
  router.push({ path: '/myflow/task-detail', query: { taskId: row.id } });
}
</script>

<template>
  <BaseSearchTablePage
    ref="pageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #name="{ row }">
      <Button size="small" type="link" @click="openTask(row)">
        {{ row.processDefinitionName }}
      </Button>
    </template>
    <template #businessKey="{ row }">{{ row.businessKey || '—' }}</template>
    <template #startUser="{ row }">
      {{ userNameOf(row.startUserId) || '—' }}
    </template>
    <template #assignee="{ row }">
      <span v-if="row.assignee">
        {{ userNameOf(row.assignee) }}
        <span
          v-if="row.delegationState === 'PENDING'"
          class="text-xs text-[var(--base-warning)]"
        >
          (委派中)
        </span>
      </span>
      <span v-else class="text-xs text-[var(--base-neutral-400)]">
        候选待办
      </span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openTask(row)">处理</Button>
    </template>
  </BaseSearchTablePage>

  <UserPickerModal
    ref="userPickerRef"
    title="选择发起人"
    @confirm="onPickStartUser"
  />
</template>
