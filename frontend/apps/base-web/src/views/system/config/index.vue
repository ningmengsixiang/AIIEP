<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysConfig } from '#/api/system-admin';

import { reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  addConfigApi,
  deleteConfigApi,
  getConfigListApi,
  updateConfigApi,
} from '#/api/system-admin';

defineOptions({ name: 'SystemConfig' });

const refreshKey = ref(0);
const saving = ref(false);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入参数名称' },
      fieldName: 'configName',
      label: '参数名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入参数键名' },
      fieldName: 'configKey',
      label: '参数键名',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '系统内置', value: 'Y' },
          { label: '自定义', value: 'N' },
        ],
        placeholder: '请选择类型',
      },
      fieldName: 'configType',
      label: '系统内置',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'configName', minWidth: 160, title: '参数名称' },
    { field: 'configKey', minWidth: 200, title: '参数键名' },
    { field: 'configValue', minWidth: 200, title: '参数键值' },
    {
      field: 'configType',
      slots: { default: 'configType' },
      title: '系统内置',
      width: 100,
    },
    { field: 'remark', minWidth: 160, title: '备注' },
    { field: 'createTime', title: '创建时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 130 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getConfigListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const editingId = ref<null | number>(null);

function blankForm() {
  return {
    configName: '',
    configKey: '',
    configValue: '',
    configType: 'N',
    remark: '',
  };
}

const configForm = reactive(blankForm());

function openCreate() {
  editingId.value = null;
  Object.assign(configForm, blankForm());
  modalOpen.value = true;
}

function openEdit(row: SysConfig) {
  editingId.value = row.configId;
  Object.assign(configForm, {
    configName: row.configName,
    configKey: row.configKey,
    configValue: row.configValue ?? '',
    configType: row.configType || 'N',
    remark: row.remark ?? '',
  });
  modalOpen.value = true;
}

async function saveConfig() {
  if (!configForm.configName.trim() || !configForm.configKey.trim()) {
    message.warning('请填写参数名称和参数键名');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      configName: configForm.configName.trim(),
      configKey: configForm.configKey.trim(),
      configValue: configForm.configValue,
      configType: configForm.configType,
      remark: configForm.remark,
      ...(editingId.value ? { configId: editingId.value } : {}),
    };
    await (editingId.value ? updateConfigApi(payload) : addConfigApi(payload));
    message.success('保存成功');
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function removeConfig(row: SysConfig) {
  Modal.confirm({
    content: `确认删除参数「${row.configName}」?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteConfigApi(row.configId);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除参数',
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
      <Button type="primary" @click="openCreate">新增参数</Button>
    </template>
    <template #configType="{ row }">
      <BaseStatusTag
        :text="row.configType === 'Y' ? '系统内置' : '自定义'"
        :tone="row.configType === 'Y' ? 'blue' : undefined"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button danger size="small" type="link" @click="removeConfig(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? '编辑参数' : '新增参数'"
    wrap-class-name="base-modal-sm"
    @ok="saveConfig"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="参数名称" required>
          <Input
            v-model:value="configForm.configName"
            placeholder="如:系统名称"
          />
        </FormItem>
        <FormItem label="参数键名" required>
          <Input
            v-model:value="configForm.configKey"
            placeholder="如:sys.name"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="参数键值">
          <Textarea v-model:value="configForm.configValue" :rows="3" />
        </FormItem>
        <FormItem label="系统内置">
          <Select
            v-model:value="configForm.configType"
            :options="[
              { label: '系统内置', value: 'Y' },
              { label: '自定义', value: 'N' },
            ]"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea v-model:value="configForm.remark" :rows="2" />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
