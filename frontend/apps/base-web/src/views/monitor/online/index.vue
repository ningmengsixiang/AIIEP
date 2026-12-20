<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOnline } from '#/api/system-admin';

import { ref } from 'vue';

import { BaseSearchTablePage } from '@base/ui-kit';
import { Button, message, Modal } from 'ant-design-vue';

import { forceLogoutApi, getOnlineListApi } from '#/api/system-admin';

defineOptions({ name: 'MonitorOnline' });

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
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'userName', title: '用户账号', width: 130 },
    { field: 'deptName', minWidth: 160, title: '所属部门' },
    { field: 'ipaddr', title: '登录地址', width: 140 },
    { field: 'loginLocation', title: '登录地点', width: 140 },
    { field: 'browser', title: '浏览器', width: 120 },
    { field: 'os', title: '操作系统', width: 130 },
    { field: 'loginTime', title: '登录时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 110 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getOnlineListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function forceLogout(row: SysOnline) {
  Modal.confirm({
    content: `确认强退用户「${row.userName}」?强退后该用户需重新登录`,
    okText: '强退',
    okType: 'danger',
    onOk: async () => {
      await forceLogoutApi(row.tokenId);
      message.success('已强退');
      refreshKey.value++;
    },
    title: '强退用户',
  });
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #action="{ row }">
      <Button danger size="small" type="link" @click="forceLogout(row)">
        强退
      </Button>
    </template>
  </BaseSearchTablePage>
</template>
