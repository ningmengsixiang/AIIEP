<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusGuidanceContent } from '#/api/focus/familySupport';

import { computed, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Checkbox,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Radio,
  Select,
  Textarea,
  Upload,
} from 'ant-design-vue';

import {
  approveFocusGuidanceApi,
  createFocusGuidanceApi,
  getFocusGuidanceListApi,
  offlineFocusGuidanceApi,
  submitFocusGuidanceApi,
  updateFocusGuidanceApi,
  uploadGuidanceMediaApi,
} from '#/api/focus/familySupport';

defineOptions({ name: 'FocusFamilyLibrary' });

const DIMENSIONS = ['专注', '情绪', '社交', '语言', '生活自理'];
const STATUS_OPTIONS = [
  { label: '草稿', value: '0' },
  { label: '待审', value: '1' },
  { label: '已上架', value: '2' },
  { label: '已下架', value: '3' },
];
const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'brown',
  '1': 'amber',
  '2': 'green',
  '3': 'red',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:guidance:add'));
const canEditPerm = computed(() => hasPerm('focus:guidance:edit'));
const canSubmitPerm = computed(() => hasPerm('focus:guidance:submit'));
const canApprovePerm = computed(() => hasPerm('focus:guidance:approve'));
const canOfflinePerm = computed(() => hasPerm('focus:guidance:offline'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
function reloadTable() {
  (tablePageRef.value as any)?.gridApi?.query?.();
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '标题 / 正文关键字' },
      fieldName: 'keyword',
      label: '关键字',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: DIMENSIONS.map((d) => ({ label: d, value: d })),
        placeholder: '全部维度',
      },
      fieldName: 'dimension',
      label: '维度',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '家庭', value: '家庭' },
          { label: '外出', value: '外出' },
        ],
        placeholder: '全部场景',
      },
      fieldName: 'scene',
      label: '场景',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'InputNumber',
      componentProps: { max: 18, min: 0, placeholder: '0-18' },
      fieldName: 'age',
      label: '适用年龄',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'contentNo', title: '内容编号', width: 132 },
    { field: 'title', slots: { default: 'title' }, title: '标题', minWidth: 200 },
    { field: 'dimension', slots: { default: 'dimension' }, title: '维度', width: 90 },
    { field: 'ageRange', title: '适用年龄', width: 92 },
    { field: 'sceneTags', slots: { default: 'scenes' }, title: '场景标签', width: 110 },
    { field: 'contentTypeLabel', title: '类型', width: 75 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    { field: 'isAiGenerated', slots: { default: 'ai' }, title: 'AI', width: 78 },
    { field: 'authorName', title: '作者', width: 90 },
    { field: 'reviewerName', title: '审核人', width: 90 },
    { field: 'viewCount', title: '浏览', width: 68 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 250 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusGuidanceListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

/* ===== 新建 / 编辑 ===== */
const editOpen = ref(false);
const editingId = ref<number | string | undefined>();
const submitting = ref(false);
const form = reactive({
  title: '',
  dimension: '专注',
  ageMin: undefined as number | undefined,
  ageMax: undefined as number | undefined,
  sceneTags: ['家庭'] as string[],
  contentType: '1',
  mediaIds: [] as string[],
  body: '',
  isAiGenerated: '0',
});

function resetForm() {
  editingId.value = undefined;
  form.title = '';
  form.dimension = '专注';
  form.ageMin = undefined;
  form.ageMax = undefined;
  form.sceneTags = ['家庭'];
  form.contentType = '1';
  form.mediaIds = [];
  form.body = '';
  form.isAiGenerated = '0';
}

function openCreate() {
  resetForm();
  editOpen.value = true;
}

function openEdit(row: FocusGuidanceContent) {
  editingId.value = row.id;
  form.title = row.title ?? '';
  form.dimension = row.dimension ?? '专注';
  form.ageMin = row.ageMin;
  form.ageMax = row.ageMax;
  form.sceneTags = row.sceneTags?.length ? [...row.sceneTags] : ['家庭'];
  form.contentType = row.contentType ?? '1';
  form.mediaIds = [...(row.mediaIds ?? [])];
  form.body = row.body ?? '';
  form.isAiGenerated = row.isAiGenerated === '1' ? '1' : '0';
  editOpen.value = true;
}

const uploading = ref(false);
async function handleUpload(options: any) {
  const file = options.file as File;
  uploading.value = true;
  try {
    const kind = file.type.startsWith('video/') ? 'video' : 'image';
    const res = await uploadGuidanceMediaApi(file, kind);
    if (!form.mediaIds.includes(res.fileId)) {
      form.mediaIds.push(res.fileId);
    }
    message.success('媒体上传成功');
    options.onSuccess?.(res);
  } catch (error: any) {
    message.error(error?.message || '上传失败');
    options.onError?.(error);
  } finally {
    uploading.value = false;
  }
}

function removeMedia(fileId: string) {
  form.mediaIds = form.mediaIds.filter((id) => id !== fileId);
}

async function submitForm() {
  if (!form.title.trim()) {
    message.warning('请填写标题');
    return;
  }
  if (!form.sceneTags.length) {
    message.warning('请至少选择 1 个场景标签');
    return;
  }
  if (!form.body.trim()) {
    message.warning('请填写正文内容');
    return;
  }
  if (form.contentType === '2' && !form.mediaIds.some((id) => /\.(mp4|mov|m4v|webm|3gp)$/i.test(id))) {
    message.warning('短视频内容至少上传 1 个视频');
    return;
  }
  submitting.value = true;
  try {
    const payload = {
      title: form.title.trim(),
      dimension: form.dimension,
      ageMin: form.ageMin,
      ageMax: form.ageMax,
      sceneTags: form.sceneTags,
      contentType: form.contentType,
      mediaIds: form.mediaIds,
      body: form.body.trim(),
      isAiGenerated: form.isAiGenerated,
    };
    if (editingId.value) {
      await updateFocusGuidanceApi(editingId.value, payload);
      message.success('指导内容已保存');
    } else {
      await createFocusGuidanceApi(payload);
      message.success('指导内容已保存为草稿');
    }
    editOpen.value = false;
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '保存失败');
  } finally {
    submitting.value = false;
  }
}

/* ===== 提交审核 ===== */
async function onRowSubmit(row: FocusGuidanceContent) {
  try {
    await submitFocusGuidanceApi(row.id);
    message.success('已提交审核');
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '提交审核失败');
  }
}

/* ===== 审核上架 ===== */
const approveOpen = ref(false);
const approveRow = ref<FocusGuidanceContent>();
const approveSubmitting = ref(false);
function openApprove(row: FocusGuidanceContent) {
  approveRow.value = row;
  approveOpen.value = true;
}
async function confirmApprove() {
  if (!approveRow.value) return;
  approveSubmitting.value = true;
  try {
    await approveFocusGuidanceApi(approveRow.value.id);
    message.success('审核上架成功');
    approveOpen.value = false;
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '审核失败');
  } finally {
    approveSubmitting.value = false;
  }
}

/* ===== 下架 ===== */
const offlineOpen = ref(false);
const offlineRow = ref<FocusGuidanceContent>();
const offlineReason = ref('');
const offlineSubmitting = ref(false);
function openOffline(row: FocusGuidanceContent) {
  offlineRow.value = row;
  offlineReason.value = '';
  offlineOpen.value = true;
}
async function confirmOffline() {
  if (!offlineRow.value) return;
  if (!offlineReason.value.trim()) {
    message.warning('请填写下架原因');
    return;
  }
  offlineSubmitting.value = true;
  try {
    await offlineFocusGuidanceApi(offlineRow.value.id, {
      reason: offlineReason.value.trim(),
    });
    message.success('内容已下架');
    offlineOpen.value = false;
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '下架失败');
  } finally {
    offlineSubmitting.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" class="btn-guidance-add" type="primary" @click="openCreate">
        新建内容
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="仅已上架内容家长端可见；审核人不能是作者；AI 生成内容须人工审核并带标识"
        tone="purple"
      />
    </template>

    <template #title="{ row }">
      <div class="gs-title">{{ row.title }}</div>
      <div v-if="row.mediaIds?.length" class="gs-sub">媒体 {{ row.mediaIds.length }} 个</div>
    </template>
    <template #dimension="{ row }">
      <BaseStatusTag :text="row.dimensionLabel || row.dimension || '-'" tone="blue" />
    </template>
    <template #scenes="{ row }">
      <span>{{ (row.sceneTags ?? []).join(' / ') || '-' }}</span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || '-'"
        :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
    </template>
    <template #ai="{ row }">
      <BaseStatusTag
        v-if="row.aiFlag === '1' || row.isAiGenerated === '1'"
        text="AI 生成"
        tone="purple"
      />
      <span v-else>-</span>
    </template>
    <template #action="{ row }">
      <div class="gs-actions">
        <Button
          v-if="row.canEdit && canEditPerm"
          class="btn-guidance-edit"
          size="small"
          type="link"
          @click="openEdit(row)"
        >
          编辑
        </Button>
        <Button
          v-if="row.canSubmit && canSubmitPerm"
          class="btn-guidance-submit"
          size="small"
          type="link"
          @click="onRowSubmit(row)"
        >
          提交审核
        </Button>
        <Button
          v-if="row.canApprove && canApprovePerm"
          class="btn-guidance-approve"
          size="small"
          type="link"
          @click="openApprove(row)"
        >
          审核上架
        </Button>
        <Button
          v-if="row.canOffline && canOfflinePerm"
          class="btn-guidance-offline"
          danger
          size="small"
          type="link"
          @click="openOffline(row)"
        >
          下架
        </Button>
      </div>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="submitting"
    :ok-text="editingId ? '保存修改' : '保存草稿'"
    :title="editingId ? '编辑指导内容' : '新建指导内容'"
    width="720px"
    @ok="submitForm"
  >
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="标题" required>
          <Input
            v-model:value="form.title"
            class="guidance-title-input"
            :maxlength="200"
            placeholder="请输入指导内容标题"
            show-count
          />
        </FormItem>
        <FormItem label="维度" required>
          <Select
            v-model:value="form.dimension"
            class="guidance-dimension-select"
            :options="DIMENSIONS.map((d) => ({ label: d, value: d }))"
          />
        </FormItem>
        <FormItem label="内容类型" required>
          <Radio.Group v-model:value="form.contentType">
            <Radio value="1">图文</Radio>
            <Radio value="2">短视频</Radio>
          </Radio.Group>
        </FormItem>
        <FormItem label="适用年龄下限">
          <InputNumber
            v-model:value="form.ageMin"
            class="guidance-age-min"
            :max="18"
            :min="0"
            placeholder="0"
            style="width: 100%"
          />
        </FormItem>
        <FormItem label="适用年龄上限">
          <InputNumber
            v-model:value="form.ageMax"
            class="guidance-age-max"
            :max="18"
            :min="0"
            placeholder="18"
            style="width: 100%"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="场景标签" required>
          <Checkbox.Group v-model:value="form.sceneTags">
            <Checkbox value="家庭">家庭</Checkbox>
            <Checkbox value="外出">外出</Checkbox>
          </Checkbox.Group>
        </FormItem>
      </div>

      <FormItem label="媒体文件（图片 / 短视频，最多 6 个）">
        <div class="guidance-upload-row">
          <Upload
            accept="image/*,video/*"
            :custom-request="handleUpload"
            :disabled="uploading || form.mediaIds.length >= 6"
            :show-upload-list="false"
          >
            <Button class="btn-guidance-upload" :loading="uploading">
              上传图片 / 视频
            </Button>
          </Upload>
          <span class="gs-sub">本地媒体存储，单文件 ≤10MB</span>
        </div>
        <div v-if="form.mediaIds.length" class="guidance-media-list">
          <div
            v-for="fid in form.mediaIds"
            :key="fid"
            class="guidance-media-chip"
          >
            <span>{{ fid }}</span>
            <Button danger size="small" type="link" @click="removeMedia(fid)">移除</Button>
          </div>
        </div>
      </FormItem>

      <FormItem label="正文（步骤 / 注意事项）" required>
        <Textarea
          v-model:value="form.body"
          class="guidance-body-input"
          :maxlength="5000"
          :rows="5"
          placeholder="填写具体做法、步骤与注意事项；不使用诊断性表述"
          show-count
        />
      </FormItem>

      <FormItem>
        <Checkbox
          :checked="form.isAiGenerated === '1'"
          @change="(e: any) => (form.isAiGenerated = e.target.checked ? '1' : '0')"
        >
          该内容由 AI 生成（上架后展示「AI 生成」标识，须人工审核）
        </Checkbox>
      </FormItem>
    </Form>
  </Modal>

  <Modal
    v-model:open="approveOpen"
    :confirm-loading="approveSubmitting"
    ok-text="确认上架"
    title="审核上架"
    @ok="confirmApprove"
  >
    <div class="gs-confirm-text">
      确认审核通过并上架《{{ approveRow?.title }}》？上架后家长端可见。
    </div>
  </Modal>

  <Modal
    v-model:open="offlineOpen"
    :confirm-loading="offlineSubmitting"
    ok-text="确认下架"
    title="下架指导内容"
    @ok="confirmOffline"
  >
    <div class="gs-confirm-text">
      下架后家长端不可再查看《{{ offlineRow?.title }}》，历史已读不追回。
    </div>
    <Textarea
      v-model:value="offlineReason"
      class="guidance-offline-reason"
      :maxlength="500"
      :rows="3"
      placeholder="请填写下架原因（必填）"
      show-count
    />
  </Modal>
</template>

<style scoped>
.gs-title {
  font-weight: 600;
}

.gs-sub {
  font-size: 12px;
  color: #8a9491;
}

.gs-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
}

.guidance-upload-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.guidance-media-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 8px;
}

.guidance-media-chip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 8px;
  font-size: 12px;
  background: #f6f8f7;
  border-radius: 4px;
}

.gs-confirm-text {
  margin-bottom: 10px;
  line-height: 1.7;
}
</style>
