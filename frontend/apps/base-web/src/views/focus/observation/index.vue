<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type { FocusObservation } from '#/api/focus/observation';
import type { FocusSession } from '#/api/focus/session';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore, useUserStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag, dictToneOf } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  addFocusObservationApi,
  getFocusObservationDetailApi,
  getFocusObservationListApi,
  removeFocusObservationApi,
  updateFocusObservationApi,
} from '#/api/focus/observation';
import { getFocusSessionListApi } from '#/api/focus/session';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusObservationList' });

const SCENE_OPTIONS = [
  { label: '课堂', value: '1' },
  { label: '训练', value: '2' },
  { label: '家庭', value: '3' },
];
const SCENE_LABELS: Record<string, string> = {
  '1': '课堂',
  '2': '训练',
  '3': '家庭',
};
const SCENE_TONES: Record<string, BaseTone> = {
  '1': 'blue',
  '2': 'purple',
  '3': 'teal',
};
const DATA_SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '专业观察',
  '3': '模拟数据',
};
const SESSION_STATUS_LABELS: Record<string, string> = {
  '0': '进行中',
  '1': '完成',
  '2': '中止',
};
const SESSION_STATUS_TONES: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'green',
  '2': 'orange',
};

const accessStore = useAccessStore();
const userStore = useUserStore();
const currentUserId = computed(() => String(userStore.userInfo?.userId ?? ''));
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const isAdmin = computed(() => accessCodes.value.includes('*:*:*'));
const canAdd = computed(() => hasPerm('focus:observation:add'));
const canEdit = computed(() => hasPerm('focus:observation:edit'));
const canRemove = computed(() => hasPerm('focus:observation:remove'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const children = ref<FocusChild[]>([]);
const obsTags = ref<DictDataItem[]>([]);
const tagOptions = computed(() => toOptions(obsTags.value));
const childOptions = computed(() =>
  children.value.map((child) => ({
    label: `${child.name ?? '未命名'}${child.childNo ? ` · ${child.childNo}` : ''}`,
    value: String(child.id),
  })),
);

function reloadTable() {
  const gridApi = (tablePageRef.value as any)?.gridApi;
  gridApi?.query?.();
}

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-';
}

function tagLabel(code: string) {
  return dictLabel(obsTags.value, code);
}

function tagTone(code: string) {
  return dictToneOf(obsTags.value, code) ?? 'blue';
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '儿童姓名 / 观察描述' },
      fieldName: 'keyword',
      label: '关键字',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: childOptions.value,
        optionFilterProp: 'label',
        placeholder: '全部儿童',
        showSearch: true,
      },
      fieldName: 'childId',
      label: '儿童',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: SCENE_OPTIONS,
        placeholder: '全部场景',
      },
      fieldName: 'scene',
      label: '场景',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: tagOptions.value,
        placeholder: '全部标签',
      },
      fieldName: 'tag',
      label: '标签',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '观察日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'obsTime',
      slots: { default: 'obsTime' },
      title: '观察时间',
      width: 165,
    },
    {
      field: 'childName',
      slots: { default: 'child' },
      title: '儿童',
      width: 165,
    },
    {
      field: 'scene',
      slots: { default: 'scene' },
      title: '场景',
      width: 90,
    },
    {
      field: 'tags',
      slots: { default: 'tags' },
      title: '标签',
      width: 190,
    },
    {
      field: 'content',
      slots: { default: 'content' },
      title: '观察描述',
      minWidth: 260,
    },
    {
      field: 'recorderName',
      slots: { default: 'recorder' },
      title: '记录人 / 来源',
      width: 145,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 170,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusObservationListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadBaseOptions() {
  const [childRes, dictRes] = await Promise.all([
    getFocusChildListApi({ currentPage: 1, pageSize: 200 }, {}).catch(() => ({
      items: [],
      total: 0,
    })),
    getDictsApi('focus_obs_tag').catch((): DictDataItem[] => []),
  ]);
  children.value = childRes.items ?? [];
  obsTags.value = dictRes;
}

/* ===== 详情 ===== */
const detailOpen = ref(false);
const detailLoading = ref(false);
const detail = ref<FocusObservation | undefined>(undefined);

async function openDetail(row: FocusObservation) {
  detail.value = row;
  detailOpen.value = true;
  detailLoading.value = true;
  try {
    detail.value = (await getFocusObservationDetailApi(row.id)) ?? row;
  } finally {
    detailLoading.value = false;
  }
}

/* ===== 新增 / 编辑 ===== */
function nowStr() {
  const d = new Date();
  const p = (n: number) => `${n}`.padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}

const modalOpen = ref(false);
const submitting = ref(false);
const modalMode = ref<'add' | 'edit'>('add');
const form = reactive<{
  childId?: string;
  content: string;
  dataSource: string;
  id?: number | string;
  obsTime: string;
  remark: string;
  scene: string;
  sessionId?: string;
  tags: string[];
}>({
  childId: undefined,
  content: '',
  dataSource: '2',
  id: undefined,
  obsTime: nowStr(),
  remark: '',
  scene: '2',
  sessionId: undefined,
  tags: [],
});
const sessionOptions = ref<{ label: string; value: string }[]>([]);
const sessionLoading = ref(false);

async function loadChildSessions(childId?: string) {
  sessionOptions.value = [];
  if (!childId) {
    return;
  }
  sessionLoading.value = true;
  try {
    const res = await getFocusSessionListApi(
      { currentPage: 1, pageSize: 50 },
      { childId },
    );
    const list: FocusSession[] = res.items ?? [];
    sessionOptions.value = list.map((s) => ({
      label: `${s.sessionId || '场次'} · ${fmtTime(s.startTime)} · ${
        SESSION_STATUS_LABELS[s.status ?? ''] || s.status || '-'
      }`,
      value: s.sessionId ?? '',
    }));
  } catch {
    sessionOptions.value = [];
  } finally {
    sessionLoading.value = false;
  }
}

async function onChildChange() {
  form.sessionId = undefined;
  await loadChildSessions(form.childId);
}

function openAdd() {
  if (!canAdd.value) {
    return;
  }
  modalMode.value = 'add';
  form.id = undefined;
  form.childId = undefined;
  form.scene = '2';
  form.tags = [];
  form.content = '';
  form.obsTime = nowStr();
  form.sessionId = undefined;
  form.dataSource = '2';
  form.remark = '';
  sessionOptions.value = [];
  modalOpen.value = true;
}

async function openEdit(row: FocusObservation) {
  if (!canEdit.value || !row.editable) {
    return;
  }
  modalMode.value = 'edit';
  form.id = row.id;
  form.childId =
    row.childId === null || row.childId === undefined
      ? undefined
      : String(row.childId);
  form.scene = row.scene ?? '2';
  form.tags = [...(row.tags ?? [])];
  form.content = row.content ?? '';
  form.obsTime = row.obsTime ? fmtTime(row.obsTime) : nowStr();
  if (form.obsTime === '-') {
    form.obsTime = nowStr();
  }
  form.sessionId = row.sessionId || undefined;
  form.dataSource = row.dataSource ?? '2';
  form.remark = row.remark ?? '';
  await loadChildSessions(form.childId);
  if (
    form.sessionId &&
    !sessionOptions.value.some((o) => o.value === form.sessionId)
  ) {
    sessionOptions.value.unshift({
      label: `${form.sessionId} · ${fmtTime(row.sessionStartTime)}`,
      value: form.sessionId,
    });
  }
  modalOpen.value = true;
}

function validateForm(): string | undefined {
  if (!form.childId) {
    return '请选择儿童';
  }
  if (!form.scene) {
    return '请选择场景';
  }
  if (!form.tags || form.tags.length === 0) {
    return '请至少选择一个观察标签';
  }
  if (form.tags.length > 6) {
    return '观察标签最多选择 6 项';
  }
  if (!form.content.trim()) {
    return '请填写观察描述';
  }
  if (form.content.trim().length > 2000) {
    return '观察描述不超过 2000 字';
  }
  if (!form.obsTime) {
    return '请选择观察时间';
  }
  if (form.remark.length > 500) {
    return '备注不超过 500 字';
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const childId = form.childId;
  if (!childId) {
    return;
  }
  const payload = {
    childId,
    content: form.content.trim(),
    dataSource: form.dataSource || '2',
    obsTime: form.obsTime,
    remark: form.remark.trim() || undefined,
    scene: form.scene,
    sessionId: form.sessionId || undefined,
    tags: [...form.tags],
  };
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusObservationApi(form.id, payload);
      message.success('观察记录已修改');
    } else {
      await addFocusObservationApi(payload);
      message.success('观察记录已新增');
    }
    modalOpen.value = false;
    reloadTable();
  } finally {
    submitting.value = false;
  }
}

/* ===== 删除（软删 + 原因） ===== */
const deleteOpen = ref(false);
const deleteSubmitting = ref(false);
const deleteTarget = ref<FocusObservation | undefined>(undefined);
const deleteReason = ref('');

function openRemove(row: FocusObservation) {
  if (!canRemove.value) {
    return;
  }
  deleteTarget.value = row;
  deleteReason.value = '';
  deleteOpen.value = true;
}

async function submitRemove() {
  if (!deleteTarget.value) {
    return;
  }
  const reason = deleteReason.value.trim();
  if (!reason) {
    message.warning('请填写删除原因');
    return;
  }
  if (reason.length > 200) {
    message.warning('删除原因不超过 200 字');
    return;
  }
  deleteSubmitting.value = true;
  try {
    await removeFocusObservationApi(deleteTarget.value.id, reason);
    message.success('观察记录已软删除，原始记录与删除原因保留留痕');
    deleteOpen.value = false;
    reloadTable();
  } finally {
    deleteSubmitting.value = false;
  }
}

function canRemoveRow(row: FocusObservation) {
  if (!canRemove.value) {
    return false;
  }
  if (isAdmin.value) {
    return true;
  }
  return (
    row.recorderId !== undefined &&
    row.recorderId !== null &&
    String(row.recorderId) === currentUserId.value
  );
}

onMounted(async () => {
  await loadBaseOptions();
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="openAdd">
        新增观察记录
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag text="无有效同意仅可查看，不能新增或修改" tone="purple" />
    </template>

    <template #obsTime="{ row }">
      <span class="ob-time">{{ fmtTime(row.obsTime) }}</span>
    </template>
    <template #child="{ row }">
      <Button class="ob-link" size="small" type="link" @click="openDetail(row)">
        {{ row.childName || '-' }}
      </Button>
      <div v-if="row.childNo" class="ob-sub">{{ row.childNo }}</div>
    </template>
    <template #scene="{ row }">
      <BaseStatusTag
        :text="SCENE_LABELS[row.scene ?? ''] || row.scene || '-'"
        :tone="SCENE_TONES[row.scene ?? ''] ?? 'blue'"
      />
    </template>
    <template #tags="{ row }">
      <div class="ob-tags">
        <BaseStatusTag
          v-for="tag in row.tags ?? []"
          :key="tag"
          :text="tagLabel(tag)"
          :tone="tagTone(tag)"
        />
        <span v-if="(row.tags ?? []).length === 0" class="ob-sub">-</span>
      </div>
    </template>
    <template #content="{ row }">
      <div class="ob-content" :title="row.content">
        {{ row.content || '-' }}
      </div>
    </template>
    <template #recorder="{ row }">
      <div class="ob-cell">
        <span class="ob-cell__title">{{ row.recorderName || '-' }}</span>
        <span class="ob-sub">
          {{
            DATA_SOURCE_LABELS[row.dataSource ?? ''] || row.dataSource || '-'
          }}
        </span>
      </div>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openDetail(row)">查看</Button>
      <Button
        v-if="canEdit && row.editable"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canRemoveRow(row)"
        danger
        size="small"
        type="link"
        @click="openRemove(row)"
      >
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    title="观察记录详情"
    wrap-class-name="base-modal-md"
  >
    <Descriptions bordered :column="2" :loading="detailLoading" size="small">
      <DescriptionsItem label="儿童">
        {{ detail?.childName || '-' }}
        <span v-if="detail?.childNo" class="ob-sub">
          （{{ detail.childNo }}）
        </span>
      </DescriptionsItem>
      <DescriptionsItem label="观察时间">
        {{ fmtTime(detail?.obsTime) }}
      </DescriptionsItem>
      <DescriptionsItem label="场景">
        <BaseStatusTag
          :text="SCENE_LABELS[detail?.scene ?? ''] || detail?.scene || '-'"
          :tone="SCENE_TONES[detail?.scene ?? ''] ?? 'blue'"
        />
      </DescriptionsItem>
      <DescriptionsItem label="记录人 / 来源">
        {{ detail?.recorderName || '-' }} ·
        {{
          DATA_SOURCE_LABELS[detail?.dataSource ?? ''] ||
          detail?.dataSource ||
          '-'
        }}
      </DescriptionsItem>
      <DescriptionsItem label="标签" :span="2">
        <div class="ob-tags">
          <BaseStatusTag
            v-for="tag in detail?.tags ?? []"
            :key="tag"
            :text="tagLabel(tag)"
            :tone="tagTone(tag)"
          />
        </div>
      </DescriptionsItem>
      <DescriptionsItem label="关联训练场次" :span="2">
        <template v-if="detail?.sessionId">
          <span class="ob-mono">{{ detail.sessionId }}</span>
          <BaseStatusTag
            v-if="detail.sessionStatus"
            class="ml-2"
            :text="
              SESSION_STATUS_LABELS[detail.sessionStatus] ||
              detail.sessionStatus
            "
            :tone="SESSION_STATUS_TONES[detail.sessionStatus] ?? 'blue'"
          />
          <span class="ob-sub ml-2">
            开始 {{ fmtTime(detail.sessionStartTime) }}
          </span>
        </template>
        <template v-else>-</template>
      </DescriptionsItem>
      <DescriptionsItem label="观察描述" :span="2">
        <div class="ob-detail-content">{{ detail?.content || '-' }}</div>
      </DescriptionsItem>
      <DescriptionsItem v-if="detail?.remark" label="备注" :span="2">
        {{ detail.remark }}
      </DescriptionsItem>
      <DescriptionsItem label="创建时间">
        {{ fmtTime(detail?.createTime) }}
      </DescriptionsItem>
      <DescriptionsItem label="更新时间">
        {{ fmtTime(detail?.updateTime) }}
      </DescriptionsItem>
    </Descriptions>
  </Modal>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="submitting"
    :ok-text="modalMode === 'edit' ? '保存修改' : '确认新增'"
    :title="modalMode === 'edit' ? '编辑观察记录' : '新增观察记录'"
    wrap-class-name="base-modal-md"
    @ok="submitForm"
  >
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="form.childId"
            :disabled="modalMode === 'edit'"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童"
            show-search
            @change="onChildChange"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="场景" required>
          <Select v-model:value="form.scene" :options="SCENE_OPTIONS" />
        </FormItem>
      </div>
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="观察时间" required>
          <DatePicker
            v-model:value="form.obsTime"
            class="w-full"
            show-time
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="数据来源">
          <Select
            v-model:value="form.dataSource"
            :options="[
              { label: '专业观察', value: '2' },
              { label: '设备采集', value: '1' },
            ]"
          />
        </FormItem>
      </div>
      <FormItem label="观察标签（多选，至少 1 项）" required>
        <Select
          v-model:value="form.tags"
          :max-tag-count="6"
          :options="tagOptions"
          mode="multiple"
          placeholder="如：注意力 / 情绪 / 配合度"
        />
      </FormItem>
      <FormItem label="关联训练场次（可选）">
        <Select
          v-model:value="form.sessionId"
          :allow-clear="true"
          :loading="sessionLoading"
          :options="sessionOptions"
          option-filter-prop="label"
          placeholder="可不关联；仅可选择该儿童的训练场次"
          show-search
        />
      </FormItem>
      <FormItem label="观察描述（≤2000 字）" required>
        <Textarea
          v-model:value="form.content"
          :maxlength="2000"
          :rows="4"
          placeholder="记录儿童在课堂 / 训练 / 家庭场景中的具体表现"
          show-count
        />
      </FormItem>
      <FormItem label="备注（≤500 字）">
        <Textarea
          v-model:value="form.remark"
          :maxlength="500"
          :rows="2"
          placeholder="可选补充说明"
          show-count
        />
      </FormItem>
    </Form>
  </Modal>

  <Modal
    v-model:open="deleteOpen"
    :confirm-loading="deleteSubmitting"
    ok-text="确认删除"
    title="删除观察记录"
    :ok-button-props="{ danger: true }"
    @ok="submitRemove"
  >
    <div class="ob-delete-tip">
      删除为软删除，记录保留痕迹与删除原因，删除后列表不再显示。确定删除 「{{
        deleteTarget?.childName || '-'
      }}
      · {{ fmtTime(deleteTarget?.obsTime) }}」这条观察记录吗？
    </div>
    <div class="ob-delete-label">删除原因（必填，≤200 字）</div>
    <Textarea
      v-model:value="deleteReason"
      :maxlength="200"
      :rows="3"
      placeholder="请填写删除原因，如：重复录入"
      show-count
    />
  </Modal>
</template>

<style scoped>
.ob-time {
  font-size: 12px;
  white-space: nowrap;
}

.ob-link {
  padding: 0;
  font-weight: 500;
}

.ob-sub {
  font-size: 12px;
  color: var(--base-muted);
}

.ob-mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
}

.ob-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.ob-content {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13px;
  color: var(--base-ink);
  white-space: nowrap;
}

.ob-detail-content {
  font-size: 13px;
  line-height: 1.7;
  word-break: break-all;
  white-space: pre-wrap;
}

.ob-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ob-cell__title {
  font-size: 13px;
  color: var(--base-ink);
}

.ob-delete-tip {
  margin-bottom: 12px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--base-ink);
}

.ob-delete-label {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 500;
}
</style>
