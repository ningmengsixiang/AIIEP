<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type {
  FocusHomeTask,
  FocusHomeTaskBatchItem,
} from '#/api/focus/homeTask';
import type { FocusPlanGoal } from '#/api/focus/plan';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Checkbox,
  DatePicker,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Textarea,
  Upload,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  getFocusHomeTaskListApi,
  issueBatchFocusHomeTaskApi,
  issueFocusHomeTaskApi,
  uploadHomeTaskMediaApi,
} from '#/api/focus/homeTask';
import { getFocusPlanDetailApi, getFocusPlanListApi } from '#/api/focus/plan';

defineOptions({ name: 'FocusHomeTaskList' });

const STATUS_OPTIONS = [
  { label: '待打卡', value: '0' },
  { label: '待点评', value: '1' },
  { label: '已点评', value: '2' },
  { label: '已过期', value: '3' },
  { label: '已关闭', value: '4' },
];
const STATUS_LABELS: Record<string, string> = Object.fromEntries(
  STATUS_OPTIONS.map((item) => [item.value, item.label]),
);
const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'green',
  '3': 'red',
  '4': 'brown',
};
const SOURCE_OPTIONS = [
  { label: '治疗师/医师', value: '1' },
  { label: '学校教师（简版）', value: '2' },
];
const SOURCE_LABELS: Record<string, string> = Object.fromEntries(
  SOURCE_OPTIONS.map((item) => [item.value, item.label]),
);

const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:homeTask:add'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const children = ref<FocusChild[]>([]);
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

function goDetail(row: FocusHomeTask) {
  router.push({ path: `/family/task-detail/${row.id}` });
}

function fmtDate(value?: string) {
  if (!value) return '-';
  return String(value).slice(0, 10);
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '任务编号 / 标题 / 儿童姓名' },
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
        options: STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '任务状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: SOURCE_OPTIONS,
        placeholder: '全部来源',
      },
      fieldName: 'sourceType',
      label: '下发来源',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '截止日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'taskNo', title: '任务编号', width: 132 },
    { field: 'childName', slots: { default: 'child' }, title: '儿童', width: 110 },
    { field: 'title', slots: { default: 'title' }, title: '任务标题', minWidth: 180 },
    { field: 'sourceType', slots: { default: 'source' }, title: '来源', width: 90 },
    { field: 'dueDate', slots: { default: 'dueDate' }, title: '截止日期', width: 120 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 130 },
    { field: 'issuerName', title: '下发人', width: 90 },
    { field: 'checkinCount', slots: { default: 'progress' }, title: '打卡 / 点评', width: 100 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 80 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusHomeTaskListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadChildren() {
  const res = await getFocusChildListApi(
    { currentPage: 1, pageSize: 300 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  children.value = res.items ?? [];
}

/* ===== 下发任务 ===== */
const modalOpen = ref(false);
const submitting = ref(false);
const batchMode = ref(false);
const goalLoading = ref(false);
const goalOptions = ref<{ label: string; value: string }[]>([]);
const batchChildIds = ref<string[]>([]);
const mediaFileList = ref<any[]>([]);
const goalCache = new Map<string, { label: string; value: string }[]>();

const form = reactive({
  childId: undefined as string | undefined,
  goalId: undefined as string | undefined,
  title: '',
  description: '',
  frequency: '',
  suggestDurationMin: 15 as number | undefined,
  dueDate: undefined as string | undefined,
  checkinRequire: '',
});

function resetForm() {
  form.childId = undefined;
  form.goalId = undefined;
  form.title = '';
  form.description = '';
  form.frequency = '每日 1 次';
  form.suggestDurationMin = 15;
  form.dueDate = undefined;
  form.checkinRequire = '';
  goalOptions.value = [];
  batchChildIds.value = [];
  batchMode.value = false;
  mediaFileList.value = [];
}

async function resolveActiveGoals(childId: string) {
  const key = String(childId);
  if (goalCache.has(key)) return goalCache.get(key)!;
  const res = await getFocusPlanListApi(
    { currentPage: 1, pageSize: 50 },
    { childId: key, isCurrent: '1' },
  );
  const plan = (res.items ?? []).find(
    (p) => p.isCurrent === '1' && ['3', '4'].includes(String(p.status)),
  );
  let options: { label: string; value: string }[] = [];
  if (plan?.id) {
    const detail = await getFocusPlanDetailApi(plan.id);
    options = (detail.goals ?? [])
      .filter((g: FocusPlanGoal) => g.goalType === '2' && g.status === '2')
      .map((g: FocusPlanGoal) => ({
        label: `${g.goalNo ?? ''} ${g.goalDesc ?? ''}`.trim(),
        value: String(g.id),
      }));
  }
  goalCache.set(key, options);
  return options;
}

async function onChildChange(value: any) {
  form.goalId = undefined;
  goalOptions.value = [];
  if (!value) return;
  goalLoading.value = true;
  try {
    goalOptions.value = await resolveActiveGoals(String(value));
  } catch {
    goalOptions.value = [];
  } finally {
    goalLoading.value = false;
  }
}

function openIssue() {
  resetForm();
  modalOpen.value = true;
}

async function handleMediaUpload(options: any) {
  const file = options.file as File;
  try {
    const res = await uploadHomeTaskMediaApi(file);
    options.file.url = res.url || `/api/media/${res.fileId}`;
    options.file.response = res;
    options.onSuccess?.(res);
  } catch (error: any) {
    options.onError?.(error);
    message.error(error?.message || '上传失败');
  }
}

function validateForm(): string | undefined {
  if (batchMode.value) {
    if (batchChildIds.value.length === 0) return '请至少选择 1 名儿童';
    if (batchChildIds.value.length > 10) return '批量下发单次最多 10 名儿童';
  } else {
    if (!form.childId) return '请选择儿童';
    if (!form.goalId) return '请选择已生效的短期目标';
  }
  if (!form.title.trim()) return '请填写任务标题';
  if (!form.frequency?.trim()) return '请填写建议频次';
  if (!form.suggestDurationMin) return '请填写建议时长';
  if (!form.dueDate) return '请选择截止日期';
  return undefined;
}

async function submitForm() {
  const err = validateForm();
  if (err) {
    message.warning(err);
    return;
  }
  const mediaIds = mediaFileList.value
    .map((f: any) => f.response?.fileId)
    .filter(Boolean);
  submitting.value = true;
  try {
    if (batchMode.value) {
      const items: FocusHomeTaskBatchItem[] = [];
      const template = {
        description: form.description.trim() || undefined,
        frequency: form.frequency?.trim(),
        suggestDurationMin: form.suggestDurationMin,
        dueDate: form.dueDate!,
        checkinRequire: form.checkinRequire.trim() || undefined,
        mediaIds,
      };
      for (const childId of batchChildIds.value) {
        const goals = await resolveActiveGoals(childId);
        if (goals.length === 0) {
          const name =
            children.value.find((c) => String(c.id) === String(childId))?.name ||
            childId;
          throw new Error(`「${name}」暂无已生效的短期目标，无法批量下发`);
        }
        items.push({
          ...template,
          childId,
          goalId: goals[0]!.value,
          title: form.title.trim(),
        });
      }
      await issueBatchFocusHomeTaskApi({ items });
      message.success(`已批量下发 ${items.length} 条家庭任务`);
    } else {
      await issueFocusHomeTaskApi({
        childId: form.childId!,
        goalId: form.goalId!,
        title: form.title.trim(),
        description: form.description.trim() || undefined,
        mediaIds,
        frequency: form.frequency?.trim(),
        suggestDurationMin: form.suggestDurationMin,
        dueDate: form.dueDate!,
        checkinRequire: form.checkinRequire.trim() || undefined,
      });
      message.success('家庭任务已下发');
    }
    modalOpen.value = false;
    reloadTable();
  } catch (error: any) {
    message.error(error?.message || '下发失败');
  } finally {
    submitting.value = false;
  }
}

onMounted(() => {
  void loadChildren();
});
</script>

<template>
  <BaseSearchTablePage
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="openIssue">
        下发任务
      </Button>
    </template>
    <template #extra>
      <BaseStatusTag
        text="家庭任务须由治疗师 / 医师基于已生效短期目标下发；未打卡不扣分、不展示排名"
        tone="purple"
      />
    </template>

    <template #child="{ row }">
      <div>{{ row.childName || '-' }}</div>
      <div v-if="row.childNo" class="ht-sub">{{ row.childNo }}</div>
    </template>
    <template #title="{ row }">
      <div class="ht-title">{{ row.title }}</div>
      <div v-if="row.goalDesc" class="ht-sub">{{ row.goalDesc }}</div>
    </template>
    <template #source="{ row }">
      <span>{{ SOURCE_LABELS[row.sourceType ?? ''] || row.sourceLabel || '-' }}</span>
    </template>
    <template #dueDate="{ row }">
      <div>{{ fmtDate(row.dueDate) }}</div>
      <div v-if="row.lateWindow" class="ht-warn">48h 补卡窗口</div>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.statusLabel || STATUS_LABELS[row.status ?? ''] || '-'"
        :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
      />
      <BaseStatusTag
        v-if="row.lateFlag"
        style="margin-left: 4px"
        text="补卡"
        tone="orange"
      />
    </template>
    <template #progress="{ row }">
      <span>{{ row.checkinCount ?? 0 }} / {{ row.commentCount ?? 0 }}</span>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">详情</Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="submitting"
    ok-text="确认下发"
    title="下发家庭任务"
    width="720px"
    @ok="submitForm"
  >
    <Form layout="vertical">
      <div class="ht-batch-row">
        <Checkbox v-model:checked="batchMode">批量下发（同一模板）</Checkbox>
        <span class="ht-sub">批量时将为每位儿童自动匹配当前生效 IEP 的进行中短期目标</span>
      </div>

      <div v-if="!batchMode" class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="儿童" required>
          <Select
            v-model:value="form.childId"
            :options="childOptions"
            option-filter-prop="label"
            placeholder="请选择儿童"
            show-search
            @change="onChildChange"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="短期目标（已生效）" required>
          <Select
            v-model:value="form.goalId"
            :loading="goalLoading"
            :options="goalOptions"
            option-filter-prop="label"
            placeholder="请选择该儿童已生效的短期目标"
            show-search
          />
        </FormItem>
      </div>
      <Alert
        v-if="!batchMode && form.childId && !goalLoading && goalOptions.length === 0"
        class="mb-3"
        message="该儿童暂无已生效计划中的进行中短期目标，请先在 IEP 计划中生效并启动短期目标。"
        show-icon
        type="warning"
      />

      <template v-if="batchMode">
        <FormItem label="儿童（可多选，单次最多 10 名）" required>
          <Select
            v-model:value="batchChildIds"
            :max-tag-count="6"
            :options="childOptions"
            mode="multiple"
            option-filter-prop="label"
            placeholder="请选择儿童"
            show-search
          />
        </FormItem>
      </template>

      <FormItem label="任务标题（≤100 字）" required>
        <Input
          v-model:value="form.title"
          :maxlength="100"
          placeholder="如：视觉追踪专注小游戏"
          show-count
        />
      </FormItem>
      <FormItem label="任务说明">
        <Textarea
          v-model:value="form.description"
          :maxlength="1000"
          :rows="3"
          placeholder="向家长说明任务怎么做、注意事项"
          show-count
        />
      </FormItem>
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="建议频次" required>
          <Input v-model:value="form.frequency" placeholder="如：每日 1 次" />
        </FormItem>
        <FormItem class="base-col-span-2" label="建议时长（分钟）" required>
          <InputNumber
            v-model:value="form.suggestDurationMin"
            :max="600"
            :min="1"
            class="w-full"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="截止日期" required>
          <DatePicker
            v-model:value="form.dueDate"
            class="w-full"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
      </div>
      <FormItem label="打卡要求">
        <Textarea
          v-model:value="form.checkinRequire"
          :maxlength="500"
          :rows="2"
          placeholder="如：请上传 1 张练习照片或不超过 30 秒的视频，并说明完成度"
          show-count
        />
      </FormItem>
      <FormItem label="示范图文 / 短视频（可选，≤6 个，视频 ≤30 秒）">
        <Upload
          v-model:file-list="mediaFileList"
          :custom-request="handleMediaUpload"
          :max-count="6"
          accept="image/*,video/*"
          list-type="picture"
        >
          <Button>上传示范素材</Button>
        </Upload>
        <div class="ht-sub">
          照片默认压缩；媒体仅用于家庭任务示范与打卡核验，将单独告知家长用途。
        </div>
      </FormItem>
    </Form>
  </Modal>
</template>

<style scoped>
.ht-sub {
  color: #64748b;
  font-size: 12px;
}
.ht-title {
  font-weight: 500;
}
.ht-warn {
  color: #c2410c;
  font-size: 12px;
}
.ht-batch-row {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 12px;
}
</style>