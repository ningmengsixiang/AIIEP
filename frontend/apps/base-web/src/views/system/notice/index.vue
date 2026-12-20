<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysNotice } from '#/api/system-admin';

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
  addNoticeApi,
  deleteNoticeApi,
  getNoticeListApi,
  updateNoticeApi,
} from '#/api/system-admin';

defineOptions({ name: 'SystemNotice' });

const refreshKey = ref(0);
const saving = ref(false);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入公告标题' },
      fieldName: 'noticeTitle',
      label: '公告标题',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '通知', value: '1' },
          { label: '公告', value: '2' },
        ],
        placeholder: '请选择类型',
      },
      fieldName: 'noticeType',
      label: '类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '正常', value: '0' },
          { label: '关闭', value: '1' },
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
    { field: 'noticeTitle', minWidth: 240, title: '公告标题' },
    {
      field: 'noticeType',
      slots: { default: 'noticeType' },
      title: '类型',
      width: 90,
    },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    { field: 'createBy', title: '创建人', width: 120 },
    { field: 'createTime', title: '创建时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 130 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getNoticeListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const editingId = ref<null | number>(null);

function blankForm() {
  return {
    noticeTitle: '',
    noticeType: '1',
    status: '0',
    noticeContent: '',
  };
}

const noticeForm = reactive(blankForm());

function openCreate() {
  editingId.value = null;
  Object.assign(noticeForm, blankForm());
  modalOpen.value = true;
}

function openEdit(row: SysNotice) {
  editingId.value = row.noticeId;
  Object.assign(noticeForm, {
    noticeTitle: row.noticeTitle,
    noticeType: row.noticeType || '1',
    status: row.status || '0',
    noticeContent: row.noticeContent ?? '',
  });
  modalOpen.value = true;
}

async function saveNotice() {
  if (!noticeForm.noticeTitle.trim() || !noticeForm.noticeContent.trim()) {
    message.warning('请填写公告标题和内容');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      noticeTitle: noticeForm.noticeTitle.trim(),
      noticeType: noticeForm.noticeType,
      status: noticeForm.status,
      noticeContent: noticeForm.noticeContent,
      ...(editingId.value ? { noticeId: editingId.value } : {}),
    };
    await (editingId.value ? updateNoticeApi(payload) : addNoticeApi(payload));
    message.success('保存成功');
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function removeNotice(row: SysNotice) {
  Modal.confirm({
    content: `确认删除公告「${row.noticeTitle}」?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteNoticeApi(row.noticeId);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除公告',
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
      <Button type="primary" @click="openCreate">新增公告</Button>
    </template>
    <template #noticeType="{ row }">
      <BaseStatusTag
        :text="row.noticeType === '2' ? '公告' : '通知'"
        :tone="row.noticeType === '2' ? 'purple' : 'blue'"
      />
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.status === '0' ? '正常' : '关闭'"
        :tone="row.status === '0' ? 'green' : undefined"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button danger size="small" type="link" @click="removeNotice(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? '编辑公告' : '新增公告'"
    wrap-class-name="base-modal-sm"
    @ok="saveNotice"
  >
    <Form layout="vertical">
      <FormItem label="公告标题" required>
        <Input
          v-model:value="noticeForm.noticeTitle"
          placeholder="请输入公告标题"
        />
      </FormItem>
      <div class="base-form-grid-1">
        <FormItem label="类型">
          <Select
            v-model:value="noticeForm.noticeType"
            :options="[
              { label: '通知', value: '1' },
              { label: '公告', value: '2' },
            ]"
          />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="noticeForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '关闭', value: '1' },
            ]"
          />
        </FormItem>
      </div>
      <FormItem label="公告内容" required>
        <Textarea
          v-model:value="noticeForm.noticeContent"
          :rows="10"
          placeholder="请输入公告内容"
        />
      </FormItem>
    </Form>
  </Modal>
</template>
