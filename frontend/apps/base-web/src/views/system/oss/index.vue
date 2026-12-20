<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOss } from '#/api/oss';

import { ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage } from '@base/ui-kit';
import { Button, Image, message, Modal, UploadDragger } from 'ant-design-vue';

import { deleteOssApi, getOssListApi, uploadOssApi } from '#/api/oss';
import { downloadFile } from '#/utils/download';

defineOptions({ name: 'SystemOss' });

const router = useRouter();
const refreshKey = ref(0);

const IMAGE_SUFFIXES = new Set(['bmp', 'gif', 'jpeg', 'jpg', 'png', 'webp']);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入文件名' },
      fieldName: 'fileName',
      label: '文件名',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入原名' },
      fieldName: 'originalName',
      label: '原名',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入文件后缀' },
      fieldName: 'fileSuffix',
      label: '文件后缀',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入服务商' },
      fieldName: 'service',
      label: '服务商',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'createTime',
      label: '创建时间',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'fileName', title: '文件名', minWidth: 200 },
    { field: 'originalName', title: '原名', minWidth: 180 },
    { field: 'fileSuffix', title: '后缀', width: 80 },
    {
      field: 'url',
      slots: { default: 'preview' },
      title: '预览',
      width: 90,
    },
    { field: 'service', title: '服务商', width: 110 },
    { field: 'createByName', title: '上传人', width: 110 },
    { field: 'createTime', title: '上传时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 130,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getOssListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const uploadOpen = ref(false);
const uploading = ref(false);

async function customUpload(option: any) {
  uploading.value = true;
  try {
    await uploadOssApi(option.file as File);
    message.success('上传成功');
    uploadOpen.value = false;
    refreshKey.value++;
  } catch (error) {
    option.onError?.(error);
  } finally {
    uploading.value = false;
  }
}

function confirmDelete(row: SysOss) {
  Modal.confirm({
    content: `确认删除文件「${row.originalName}»?`,
    okType: 'danger',
    title: '删除文件',
    onOk: async () => {
      await deleteOssApi(row.ossId);
      message.success('文件已删除');
      refreshKey.value++;
    },
  });
}

async function download(row: SysOss) {
  await downloadFile(
    `/resource/oss/download/${row.ossId}`,
    row.originalName || row.fileName || 'file',
  );
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="uploadOpen = true">上传文件</Button>
      <Button @click="router.push('/system/oss-config/index')">OSS配置</Button>
    </template>
    <template #preview="{ row }">
      <Image
        v-if="IMAGE_SUFFIXES.has((row.fileSuffix ?? '').toLowerCase())"
        :height="32"
        :src="row.url"
      />
      <a v-else :href="row.url" rel="noopener" target="_blank">链接</a>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="download(row)">下载</Button>
      <Button danger size="small" type="link" @click="confirmDelete(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="uploadOpen"
    :footer="null"
    title="上传文件"
    wrap-class-name="base-modal-sm"
  >
    <UploadDragger
      :custom-request="customUpload"
      :disabled="uploading"
      :show-upload-list="false"
      multiple
    >
      <p style="padding: 16px 0">
        {{ uploading ? '上传中…' : '点击或拖拽文件到此区域上传' }}
      </p>
    </UploadDragger>
  </Modal>
</template>
