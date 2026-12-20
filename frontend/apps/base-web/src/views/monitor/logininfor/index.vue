<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysLogininfor } from '#/api/system-admin';

import { ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, Input, message, Modal } from 'ant-design-vue';

import {
  cleanLogininforApi,
  deleteLogininforApi,
  getLogininforListApi,
  unlockLogininforApi,
} from '#/api/system-admin';

defineOptions({ name: 'MonitorLogininfor' });

const refreshKey = ref(0);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入登录地址' },
      fieldName: 'ipaddr',
      label: '登录地址',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入用户账号' },
      fieldName: 'userName',
      label: '用户账号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '成功', value: '0' },
          { label: '失败', value: '1' },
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
    { field: 'userName', title: '用户账号', width: 120 },
    { field: 'ipaddr', title: '登录地址', width: 140 },
    { field: 'loginLocation', title: '登录地点', width: 140 },
    { field: 'browser', title: '浏览器', width: 120 },
    { field: 'os', title: '操作系统', width: 130 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    { field: 'msg', minWidth: 180, title: '操作信息' },
    { field: 'loginTime', title: '登录时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 90 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getLogininforListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function removeRow(row: SysLogininfor) {
  Modal.confirm({
    content: `确认删除用户「${row.userName}」的这条登录日志?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteLogininforApi([row.infoId]);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除日志',
  });
}

function cleanLogs() {
  Modal.confirm({
    content: '确认清空全部登录日志?此操作不可恢复',
    okText: '清空',
    okType: 'danger',
    onOk: async () => {
      await cleanLogininforApi();
      message.success('已清空');
      refreshKey.value++;
    },
    title: '清空日志',
  });
}

const unlockOpen = ref(false);
const unlockName = ref('');
const unlocking = ref(false);

function openUnlock() {
  unlockName.value = '';
  unlockOpen.value = true;
}

async function submitUnlock() {
  const name = unlockName.value.trim();
  if (!name) {
    message.warning('请输入要解锁的用户账号');
    return;
  }
  unlocking.value = true;
  try {
    await unlockLogininforApi(name);
    message.success(`已解锁账号 ${name}`);
    unlockOpen.value = false;
  } finally {
    unlocking.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button @click="openUnlock">解锁账号</Button>
      <Button danger @click="cleanLogs">清空日志</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.status === '0' ? '成功' : '失败'"
        :tone="row.status === '0' ? 'green' : 'red'"
      />
    </template>
    <template #action="{ row }">
      <Button danger size="small" type="link" @click="removeRow(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="unlockOpen"
    :confirm-loading="unlocking"
    title="解锁账号"
    wrap-class-name="base-modal-sm"
    @ok="submitUnlock"
  >
    <div class="py-3">
      <Input
        v-model:value="unlockName"
        placeholder="请输入被锁定的用户账号"
        @press-enter="submitUnlock"
      />
    </div>
  </Modal>
</template>
