<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOssConfig } from '#/api/oss';

import { reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Radio,
  RadioGroup,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  addOssConfigApi,
  changeOssConfigStatusApi,
  deleteOssConfigApi,
  getOssConfigListApi,
  updateOssConfigApi,
} from '#/api/oss';

defineOptions({ name: 'SystemOssConfig' });

const refreshKey = ref(0);

const accessPolicyOptions = [
  { label: '私有', value: '0' },
  { label: '公开', value: '1' },
  { label: '自定义', value: '2' },
];

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入配置key' },
      fieldName: 'configKey',
      label: '配置key',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入桶名称' },
      fieldName: 'bucketName',
      label: '桶名称',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '主配置', value: '0' },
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
    { field: 'configKey', title: '配置key', width: 140 },
    { field: 'bucketName', title: '桶名称', minWidth: 150 },
    { field: 'endpoint', title: '访问站点', minWidth: 180 },
    { field: 'domain', title: '自定义域名', minWidth: 160 },
    {
      field: 'accessPolicy',
      formatter: ({ cellValue }: any) =>
        accessPolicyOptions.find((o) => o.value === cellValue)?.label ?? '-',
      title: '桶权限',
      width: 90,
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 100,
    },
    { field: 'remark', title: '备注', minWidth: 140 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 190,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getOssConfigListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const configForm = reactive({
  accessKey: '',
  accessPolicy: '1',
  bucketName: '',
  configKey: '',
  domain: '',
  endpoint: '',
  isHttps: 'N',
  prefix: '',
  region: '',
  remark: '',
  secretKey: '',
  status: '1',
});

function openCreate() {
  editingId.value = null;
  Object.assign(configForm, {
    accessKey: '',
    accessPolicy: '1',
    bucketName: '',
    configKey: '',
    domain: '',
    endpoint: '',
    isHttps: 'N',
    prefix: '',
    region: '',
    remark: '',
    secretKey: '',
    status: '1',
  });
  modalOpen.value = true;
}

function openEdit(row: SysOssConfig) {
  editingId.value = row.ossConfigId;
  Object.assign(configForm, {
    accessKey: row.accessKey ?? '',
    accessPolicy: row.accessPolicy ?? '1',
    bucketName: row.bucketName ?? '',
    configKey: row.configKey ?? '',
    domain: row.domain ?? '',
    endpoint: row.endpoint ?? '',
    isHttps: row.isHttps ?? 'N',
    prefix: row.prefix ?? '',
    region: row.region ?? '',
    remark: row.remark ?? '',
    secretKey: row.secretKey ?? '',
    status: row.status ?? '1',
  });
  modalOpen.value = true;
}

async function submitConfig() {
  if (
    !configForm.configKey.trim() ||
    !configForm.accessKey.trim() ||
    !configForm.secretKey.trim() ||
    !configForm.bucketName.trim() ||
    !configForm.endpoint.trim()
  ) {
    message.warning('请填写配置key、accessKey、secretKey、桶名称与访问站点');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      accessKey: configForm.accessKey.trim(),
      accessPolicy: configForm.accessPolicy,
      bucketName: configForm.bucketName.trim(),
      configKey: configForm.configKey.trim(),
      domain: configForm.domain.trim(),
      endpoint: configForm.endpoint.trim(),
      isHttps: configForm.isHttps,
      prefix: configForm.prefix.trim(),
      region: configForm.region.trim(),
      remark: configForm.remark.trim(),
      secretKey: configForm.secretKey.trim(),
      status: configForm.status,
    };
    if (editingId.value) {
      await updateOssConfigApi({ ossConfigId: editingId.value, ...payload });
      message.success('OSS配置已更新');
    } else {
      await addOssConfigApi(payload);
      message.success('OSS配置已新增');
    }
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function confirmActivate(row: SysOssConfig) {
  Modal.confirm({
    content: `确认将「${row.configKey}」设为主配置?当前主配置将被替换`,
    title: '设为主配置',
    onOk: async () => {
      await changeOssConfigStatusApi(row.ossConfigId, '0');
      message.success('已设为主配置');
      refreshKey.value++;
    },
  });
}

function confirmDelete(row: SysOssConfig) {
  Modal.confirm({
    content: `确认删除OSS配置「${row.configKey}»?`,
    okType: 'danger',
    title: '删除配置',
    onOk: async () => {
      await deleteOssConfigApi(row.ossConfigId);
      message.success('配置已删除');
      refreshKey.value++;
    },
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
      <Button type="primary" @click="openCreate">新增配置</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="row.status === '0' ? 'positive' : 'neutral'"
        :text="row.status === '0' ? '主配置' : '停用'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button
        v-if="row.status !== '0'"
        size="small"
        type="link"
        @click="confirmActivate(row)"
      >
        设为主配置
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
    :title="editingId ? `编辑配置 · ${configForm.configKey}` : '新增配置'"
    wrap-class-name="base-modal-md"
    @ok="submitConfig"
  >
    <Form layout="vertical">
      <div class="base-form-grid-2">
        <FormItem label="配置key" required>
          <Input
            v-model:value="configForm.configKey"
            :maxlength="100"
            placeholder="如 minio / aliyun"
          />
        </FormItem>
        <FormItem label="accessKey" required>
          <Input
            v-model:value="configForm.accessKey"
            :maxlength="100"
            placeholder="请输入accessKey"
          />
        </FormItem>
        <FormItem label="secretKey" required>
          <Input
            v-model:value="configForm.secretKey"
            :maxlength="100"
            placeholder="请输入secretKey"
          />
        </FormItem>
        <FormItem label="桶名称" required>
          <Input
            v-model:value="configForm.bucketName"
            :maxlength="100"
            placeholder="请输入桶名称"
          />
        </FormItem>
        <FormItem label="访问站点" required>
          <Input
            v-model:value="configForm.endpoint"
            :maxlength="100"
            placeholder="请输入endpoint"
          />
        </FormItem>
        <FormItem label="自定义域名">
          <Input
            v-model:value="configForm.domain"
            :maxlength="100"
            placeholder="请输入自定义域名"
          />
        </FormItem>
        <FormItem label="前缀">
          <Input
            v-model:value="configForm.prefix"
            :maxlength="100"
            placeholder="请输入路径前缀"
          />
        </FormItem>
        <FormItem label="region">
          <Input
            v-model:value="configForm.region"
            :maxlength="100"
            placeholder="请输入region"
          />
        </FormItem>
        <FormItem label="桶权限类型" required>
          <Select
            v-model:value="configForm.accessPolicy"
            :options="accessPolicyOptions"
          />
        </FormItem>
        <FormItem label="是否https">
          <RadioGroup v-model:value="configForm.isHttps">
            <Radio value="Y">是</Radio>
            <Radio value="N">否</Radio>
          </RadioGroup>
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="configForm.status"
            :options="[
              { label: '主配置', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="configForm.remark"
            :maxlength="500"
            :rows="3"
            placeholder="请输入备注"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
