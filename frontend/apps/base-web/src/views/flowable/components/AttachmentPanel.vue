<script lang="ts" setup>
import type { FlowAttachmentItem } from '#/api/flowable';

import { computed, onMounted, ref } from 'vue';

import { useUserStore } from '@vben/stores';

import { Button, message, Popconfirm, Table } from 'ant-design-vue';

import {
  deleteAttachmentApi,
  downloadAttachmentApi,
  getAttachmentListApi,
  uploadAttachmentApi,
} from '#/api/flowable';

import { useFlowUserNames } from '../userNames';

/**
 * 流程任务详情「审批附件」页签:实例级共享附件
 * - taskId 存在时展示上传入口(服务端仍会校验办理人/发起人/管理员)
 * - 实例可见人可下载;上传人或管理员可删除
 */
const props = defineProps<{ instanceId: string; taskId?: string }>();
const emit = defineEmits<{ changed: [] }>();

const userStore = useUserStore();
const { nameOf: userNameOf } = useFlowUserNames();

const acceptExtensions =
  '.jpg,.jpeg,.png,.gif,.bmp,.webp,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.zip,.rar,.7z';

const MAX_SIZE = 10 * 1024 * 1024;
const allowedExtensions = new Set(acceptExtensions.split(','));

/** 上传前客户端预校验(与服务端限制一致),避免无效请求 */
function validateFile(file: File): string | undefined {
  if (file.size > MAX_SIZE) {
    return '附件大小不能超过 10MB';
  }
  const dotIndex = file.name.lastIndexOf('.');
  const extension =
    dotIndex === -1 ? '' : file.name.slice(dotIndex).toLowerCase();
  if (!allowedExtensions.has(extension)) {
    return '不支持的附件类型,请上传图片、文档、PDF、TXT 或压缩包';
  }
  return undefined;
}

const rows = ref<FlowAttachmentItem[]>([]);
const loading = ref(false);
const uploading = ref(false);
const downloadingId = ref<number>();
const fileInputRef = ref<HTMLInputElement>();

const currentUserId = computed(() => String(userStore.userInfo?.userId ?? ''));
const isAdmin = computed(
  () =>
    userStore.userInfo?.roles?.some(
      (role) => role === 'admin' || role === 'superadmin',
    ) ?? false,
);

const columns = [
  { dataIndex: 'fileName', key: 'fileName', title: '文件名' },
  { dataIndex: 'nodeName', key: 'nodeName', title: '节点', width: 110 },
  { dataIndex: 'fileSize', key: 'fileSize', title: '大小', width: 100 },
  { dataIndex: 'uploader', key: 'uploader', title: '上传人', width: 110 },
  { dataIndex: 'createTime', key: 'createTime', title: '上传时间', width: 170 },
  { key: 'action', title: '操作', width: 130 },
];

function formatSize(size?: number) {
  if (!size || size <= 0) return '—';
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
  return `${(size / 1024 / 1024).toFixed(1)} MB`;
}

function canDelete(row: FlowAttachmentItem) {
  return (
    isAdmin.value || (row.uploader && row.uploader === currentUserId.value)
  );
}

async function load() {
  if (!props.instanceId) return;
  loading.value = true;
  try {
    rows.value = await getAttachmentListApi(props.instanceId);
  } catch {
    rows.value = [];
  } finally {
    loading.value = false;
  }
}

function pickFile() {
  fileInputRef.value?.click();
}

async function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file || !props.taskId) return;
  const invalidReason = validateFile(file);
  if (invalidReason) {
    message.warning(invalidReason);
    return;
  }
  uploading.value = true;
  try {
    await uploadAttachmentApi(props.taskId, file);
    message.success('附件已上传');
    await load();
    emit('changed');
  } finally {
    uploading.value = false;
  }
}

async function download(row: FlowAttachmentItem) {
  downloadingId.value = row.id;
  try {
    const blob = await downloadAttachmentApi(row.id);
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = row.fileName || '附件';
    link.click();
    URL.revokeObjectURL(url);
  } finally {
    downloadingId.value = undefined;
  }
}

async function remove(row: FlowAttachmentItem) {
  await deleteAttachmentApi([row.id]);
  message.success('附件已删除');
  await load();
}

onMounted(load);
</script>

<template>
  <div class="mb-3 flex items-center justify-between">
    <span class="text-sm text-[var(--base-neutral-500)]">
      支持图片、Word/Excel/PPT/PDF/TXT 与压缩包,单个文件不超过
      10MB;上传后自动写入审批记录。
    </span>
    <div>
      <input
        ref="fileInputRef"
        :accept="acceptExtensions"
        style="display: none"
        type="file"
        @change="onFileChange"
      />
      <Button :disabled="!taskId" :loading="uploading" @click="pickFile">
        上传附件
      </Button>
    </div>
  </div>
  <Table
    :columns="columns"
    :data-source="rows"
    :loading="loading"
    :pagination="false"
    row-key="id"
    size="small"
  >
    <template #bodyCell="{ column, record }">
      <template v-if="column.key === 'fileName'">
        <Button
          class="!px-0"
          :loading="downloadingId === record.id"
          size="small"
          type="link"
          @click="download(record as FlowAttachmentItem)"
        >
          {{ record.fileName }}
        </Button>
      </template>
      <template v-else-if="column.key === 'nodeName'">
        {{ record.nodeName || '—' }}
      </template>
      <template v-else-if="column.key === 'fileSize'">
        {{ formatSize(record.fileSize) }}
      </template>
      <template v-else-if="column.key === 'uploader'">
        {{ userNameOf(record.uploader) || record.uploader || '—' }}
      </template>
      <template v-else-if="column.key === 'action'">
        <Button
          size="small"
          type="link"
          @click="download(record as FlowAttachmentItem)"
        >
          下载
        </Button>
        <Popconfirm
          v-if="canDelete(record as FlowAttachmentItem)"
          cancel-text="取消"
          ok-text="删除"
          title="确认删除该附件?"
          @confirm="remove(record as FlowAttachmentItem)"
        >
          <Button danger size="small" type="link">删除</Button>
        </Popconfirm>
      </template>
    </template>
  </Table>
</template>
