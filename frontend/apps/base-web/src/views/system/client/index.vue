<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysClient } from '#/api/client';

import { reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
} from 'ant-design-vue';

import {
  addClientApi,
  changeClientStatusApi,
  deleteClientApi,
  getClientListApi,
  updateClientApi,
} from '#/api/client';
import { downloadFile } from '#/utils/download';

defineOptions({ name: 'SystemClient' });

const refreshKey = ref(0);
const pageRef = ref<InstanceType<typeof BaseSearchTablePage>>();

const grantTypeOptions = [
  { label: '密码', value: 'password' },
  { label: '短信', value: 'sms' },
  { label: '社交', value: 'social' },
  { label: '小程序', value: 'xcx' },
];

const deviceTypeOptions = [
  { label: 'PC', value: 'pc' },
  { label: '安卓', value: 'android' },
  { label: 'iOS', value: 'ios' },
  { label: '小程序', value: 'xcx' },
];

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入客户端key' },
      fieldName: 'clientKey',
      label: '客户端key',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '正常', value: '0' },
          { label: '停用', value: '1' },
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
    { field: 'clientId', title: '客户端id', width: 200 },
    { field: 'clientKey', title: '客户端key', width: 120 },
    { field: 'clientSecret', title: '客户端秘钥', width: 140 },
    {
      field: 'grantType',
      formatter: ({ cellValue }: any) =>
        (cellValue ?? '')
          .split(',')
          .filter(Boolean)
          .map(
            (v: string) =>
              grantTypeOptions.find((o) => o.value === v)?.label ?? v,
          )
          .join('、'),
      title: '授权类型',
      minWidth: 150,
    },
    {
      field: 'deviceType',
      formatter: ({ cellValue }: any) =>
        deviceTypeOptions.find((o) => o.value === cellValue)?.label ?? '-',
      title: '设备类型',
      width: 100,
    },
    { field: 'activeTimeout', title: '活跃超时(s)', width: 110 },
    { field: 'timeout', title: '固定超时(s)', width: 110 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 180,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getClientListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const editingClientId = ref('');
const clientForm = reactive({
  activeTimeout: 1800,
  clientKey: '',
  clientSecret: '',
  deviceType: 'pc',
  grantTypeList: [] as string[],
  status: '0',
  timeout: 604_800,
});

function openCreate() {
  editingId.value = null;
  editingClientId.value = '';
  Object.assign(clientForm, {
    activeTimeout: 1800,
    clientKey: '',
    clientSecret: '',
    deviceType: 'pc',
    grantTypeList: [],
    status: '0',
    timeout: 604_800,
  });
  modalOpen.value = true;
}

function openEdit(row: SysClient) {
  editingId.value = row.id;
  editingClientId.value = row.clientId ?? '';
  Object.assign(clientForm, {
    activeTimeout: row.activeTimeout ?? 1800,
    clientKey: row.clientKey ?? '',
    clientSecret: row.clientSecret ?? '',
    deviceType: row.deviceType ?? 'pc',
    grantTypeList: row.grantTypeList ?? [],
    status: row.status ?? '0',
    timeout: row.timeout ?? 604_800,
  });
  modalOpen.value = true;
}

async function submitClient() {
  if (
    !clientForm.clientKey.trim() ||
    !clientForm.clientSecret.trim() ||
    clientForm.grantTypeList.length === 0
  ) {
    message.warning('请填写客户端key、秘钥并选择授权类型');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      activeTimeout: clientForm.activeTimeout ?? -1,
      clientKey: clientForm.clientKey.trim(),
      clientSecret: clientForm.clientSecret.trim(),
      deviceType: clientForm.deviceType,
      grantTypeList: clientForm.grantTypeList,
      status: clientForm.status,
      timeout: clientForm.timeout ?? -1,
    };
    if (editingId.value) {
      await updateClientApi({ id: editingId.value, ...payload });
      message.success('客户端已更新');
    } else {
      await addClientApi(payload);
      message.success('客户端已新增');
    }
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function confirmDelete(row: SysClient) {
  Modal.confirm({
    content: `确认删除客户端「${row.clientKey}»?`,
    okType: 'danger',
    title: '删除客户端',
    onOk: async () => {
      await deleteClientApi(row.id);
      message.success('客户端已删除');
      refreshKey.value++;
    },
  });
}

function confirmChangeStatus(row: SysClient) {
  const next = row.status === '0' ? '1' : '0';
  Modal.confirm({
    content: `确认${next === '0' ? '启用' : '停用'}客户端「${row.clientKey}»?`,
    title: '变更状态',
    onOk: async () => {
      await changeClientStatusApi(row.clientId ?? '', next);
      message.success('状态已变更');
      refreshKey.value++;
    },
  });
}

async function exportClients() {
  const values = (await pageRef.value?.searchFormApi.getValues()) ?? {};
  await downloadFile('/system/client/export', `client_${Date.now()}.xlsx`, {
    method: 'POST',
    params: values,
  });
}
</script>

<template>
  <BaseSearchTablePage
    ref="pageRef"
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openCreate">新增客户端</Button>
      <Button @click="exportClients">导出</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="row.status === '0' ? 'positive' : 'risk'"
        :text="row.status === '0' ? '正常' : '停用'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="confirmChangeStatus(row)">
        {{ row.status === '0' ? '停用' : '启用' }}
      </Button>
      <Button danger size="small" type="link" @click="confirmDelete(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? `编辑客户端 · ${clientForm.clientKey}` : '新增客户端'"
    wrap-class-name="base-modal-md"
    @ok="submitClient"
  >
    <Form layout="vertical">
      <div class="base-form-grid-2">
        <FormItem v-if="editingId" label="客户端id">
          <Input :value="editingClientId" disabled />
        </FormItem>
        <FormItem label="客户端key" required>
          <Input
            v-model:value="clientForm.clientKey"
            :maxlength="64"
            placeholder="请输入客户端key"
          />
        </FormItem>
        <FormItem label="客户端秘钥" required>
          <Input
            v-model:value="clientForm.clientSecret"
            :maxlength="255"
            placeholder="请输入客户端秘钥"
          />
        </FormItem>
        <FormItem label="授权类型" required>
          <Select
            v-model:value="clientForm.grantTypeList"
            :options="grantTypeOptions"
            mode="multiple"
            placeholder="请选择授权类型"
          />
        </FormItem>
        <FormItem label="设备类型">
          <Select
            v-model:value="clientForm.deviceType"
            :options="deviceTypeOptions"
          />
        </FormItem>
        <FormItem label="Token活跃超时(秒)">
          <InputNumber
            v-model:value="clientForm.activeTimeout"
            :min="-1"
            :precision="0"
            placeholder="-1 表示不限"
          />
        </FormItem>
        <FormItem label="Token固定超时(秒)">
          <InputNumber
            v-model:value="clientForm.timeout"
            :min="-1"
            :precision="0"
            placeholder="-1 表示不限"
          />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="clientForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
