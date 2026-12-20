<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FlowModel } from '#/api/flowable';

import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, Form, FormItem, Input, message, Modal } from 'ant-design-vue';

import {
  createModelApi,
  deleteModelApi,
  deployModelApi,
  getModelListApi,
} from '#/api/flowable';

defineOptions({ name: 'FlowModel' });

const router = useRouter();
const refreshKey = ref(0);
const saving = ref(false);

const formOptions: VbenFormProps = {
  collapsed: false,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入模型名称' },
      fieldName: 'name',
      label: '模型名称',
    },
  ],
  showCollapseButton: false,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'name', minWidth: 160, title: '模型名称' },
    { field: 'key', minWidth: 140, title: '模型标识' },
    { field: 'category', title: '分类', width: 120 },
    { field: 'version', title: '版本', width: 70 },
    {
      field: 'deployed',
      slots: { default: 'deployed' },
      title: '部署状态',
      width: 100,
    },
    { field: 'lastUpdateTime', title: '更新时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 220 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getModelListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const modelForm = reactive({ category: '', key: '', name: '' });

function openCreate() {
  Object.assign(modelForm, { category: '', key: '', name: '' });
  modalOpen.value = true;
}

async function saveModel() {
  if (!modelForm.name.trim() || !modelForm.key.trim()) {
    message.warning('请填写模型名称与标识');
    return;
  }
  saving.value = true;
  try {
    await createModelApi({
      category: modelForm.category.trim(),
      key: modelForm.key.trim(),
      name: modelForm.name.trim(),
    });
    message.success('创建成功,可点击「设计」绘制流程');
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function openDesigner(row: FlowModel) {
  router.push({
    path: '/flow/designer',
    query: { id: row.id, name: row.name },
  });
}

function deploy(row: FlowModel) {
  Modal.confirm({
    content: `确认部署模型「${row.name}」? 部署后生成新版本流程定义`,
    okText: '部署',
    onOk: async () => {
      await deployModelApi(row.id);
      message.success('部署成功');
      refreshKey.value++;
    },
    title: '部署流程模型',
  });
}

function remove(row: FlowModel) {
  Modal.confirm({
    content: `确认删除模型「${row.name}」?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteModelApi(row.id);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除模型',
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
      <Button type="primary" @click="openCreate">新增模型</Button>
    </template>
    <template #deployed="{ row }">
      <BaseStatusTag
        :text="row.deployed ? '已部署' : '未部署'"
        :semantic="row.deployed ? 'positive' : 'neutral'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openDesigner(row)">设计</Button>
      <Button size="small" type="link" @click="deploy(row)">部署</Button>
      <Button danger size="small" type="link" @click="remove(row)">删除</Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    title="新增流程模型"
    wrap-class-name="base-modal-sm"
    @ok="saveModel"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="模型名称" required>
          <Input
            v-model:value="modelForm.name"
            :maxlength="50"
            placeholder="如:请假审批流程"
          />
        </FormItem>
        <FormItem label="模型标识" required>
          <Input
            v-model:value="modelForm.key"
            :maxlength="50"
            placeholder="如:leave_apply(字母开头,仅字母数字下划线)"
          />
        </FormItem>
        <FormItem label="分类">
          <Input
            v-model:value="modelForm.category"
            :maxlength="50"
            placeholder="选填,如:人事行政"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
