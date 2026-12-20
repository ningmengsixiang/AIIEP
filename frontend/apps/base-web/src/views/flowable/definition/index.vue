<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FlowDefinition } from '#/api/flowable';

import { ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, message, Modal, Textarea } from 'ant-design-vue';

import {
  deleteDeploymentApi,
  getDefinitionListApi,
  getDefinitionXmlApi,
  setDefinitionStateApi,
  startInstanceApi,
} from '#/api/flowable';

defineOptions({ name: 'FlowDefinition' });

const router = useRouter();
const refreshKey = ref(0);

const formOptions: VbenFormProps = {
  collapsed: false,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入流程名称' },
      fieldName: 'name',
      label: '流程名称',
    },
  ],
  showCollapseButton: false,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'name', minWidth: 180, title: '流程名称' },
    { field: 'key', minWidth: 140, title: '流程标识' },
    { field: 'version', title: '版本', width: 70 },
    {
      field: 'suspended',
      slots: { default: 'suspended' },
      title: '状态',
      width: 100,
    },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 260 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getDefinitionListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const xmlOpen = ref(false);
const xmlContent = ref('');
const xmlTitle = ref('');

async function viewXml(row: FlowDefinition) {
  const res = await getDefinitionXmlApi(row.id);
  xmlTitle.value = `流程定义 XML · ${res.name ?? row.name}`;
  xmlContent.value = res.xml;
  xmlOpen.value = true;
}

async function toggleState(row: FlowDefinition) {
  await setDefinitionStateApi(row.id, row.suspended);
  message.success(row.suspended ? '已激活' : '已挂起');
  refreshKey.value++;
}

const startingId = ref<string>();

/** 直接发起流程实例后跳转实例列表(不再经 URL 参数带到实例页自动发起,避免刷新重复发起) */
async function startInstance(row: FlowDefinition) {
  if (row.suspended) {
    message.warning('该流程已挂起,请先激活');
    return;
  }
  startingId.value = row.id;
  try {
    await startInstanceApi(row.id, { name: row.name });
    message.success(`已发起流程「${row.name}」`);
    router.push('/flow/instance');
  } finally {
    startingId.value = undefined;
  }
}

function remove(row: FlowDefinition) {
  Modal.confirm({
    content: `确认删除流程定义「${row.name}」? 将级联删除该部署下的所有实例与历史`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteDeploymentApi(row.deploymentId);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除流程定义',
  });
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #suspended="{ row }">
      <BaseStatusTag
        :text="row.suspended ? '已挂起' : '激活中'"
        :tone="row.suspended ? 'orange' : 'green'"
      />
    </template>
    <template #action="{ row }">
      <Button
        :loading="startingId === row.id"
        size="small"
        type="link"
        @click="startInstance(row)"
      >
        发起
      </Button>
      <Button size="small" type="link" @click="viewXml(row)">查看XML</Button>
      <Button size="small" type="link" @click="toggleState(row)">
        {{ row.suspended ? '激活' : '挂起' }}
      </Button>
      <Button danger size="small" type="link" @click="remove(row)">删除</Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="xmlOpen"
    :footer="null"
    :title="xmlTitle"
    wrap-class-name="base-modal-md"
  >
    <Textarea :rows="22" :value="xmlContent" readonly />
  </Modal>
</template>
