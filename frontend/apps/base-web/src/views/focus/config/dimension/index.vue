<script lang="ts" setup>
import type {
  FocusAssessTask,
  FocusAssessTaskForm,
  FocusDimension,
  FocusDimensionForm,
} from '#/api/focus/config';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Empty,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  addFocusAssessTaskApi,
  addFocusDimensionApi,
  getFocusDimensionListApi,
  updateFocusAssessTaskApi,
  updateFocusDimensionApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigDimension' });

interface DimensionFormState {
  description: string;
  dimensionCode: string;
  dimensionName: string;
  id?: number | string;
  sortOrder: number;
  status: string;
}

interface TaskFormState {
  dimensionCode: string;
  guideText: string;
  id?: number | string;
  levelCode: string;
  mode: 'add' | 'edit' | 'version';
  resultOptions: string;
  scoreRule: string;
  sortOrder: number;
  sourceVersion: string;
  status: string;
  taskCode: string;
  taskName: string;
  version: string;
  weight?: number;
}

const STATUS_OPTIONS = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' },
];
const RESULT_OPTIONS = new Set(['1', '2', '3', '4']);
const CODE_PATTERN = /^[A-Za-z0-9_-]+$/;
const VERSION_PATTERN = /^[A-Za-z0-9._-]+$/;
const TASK_MODES: Record<string, string> = {
  add: '新增评估任务',
  edit: '修改评估任务',
  version: '新建任务版本',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:dimension:add'));
const canEdit = computed(() => hasPerm('focus:config:dimension:edit'));

const loading = ref(false);
const errorMsg = ref('');
const dimensions = ref<FocusDimension[]>([]);
const keyword = ref('');
const statusFilter = ref<string | undefined>(undefined);

const filteredDimensions = computed<FocusDimension[]>(() => {
  const kw = keyword.value.trim().toLowerCase();
  const status = statusFilter.value;
  const result: FocusDimension[] = [];
  for (const dim of dimensions.value) {
    if (status && dim.status !== status) {
      continue;
    }
    const dimHit =
      !kw ||
      dim.dimensionCode.toLowerCase().includes(kw) ||
      dim.dimensionName.toLowerCase().includes(kw);
    if (dimHit) {
      result.push(dim);
      continue;
    }
    const tasks = (dim.tasks ?? []).filter(
      (task) =>
        task.taskCode.toLowerCase().includes(kw) ||
        task.taskName.toLowerCase().includes(kw),
    );
    if (tasks.length > 0) {
      result.push({ ...dim, taskCount: tasks.length, tasks });
    }
  }
  return result;
});

const totalTaskCount = computed(
  () => dimensions.value.flatMap((dim) => dim.tasks ?? []).length,
);
const dimensionOptions = computed(() =>
  dimensions.value.map((dim) => ({
    label: `${dim.dimensionCode} · ${dim.dimensionName}`,
    value: dim.dimensionCode,
  })),
);

async function loadDimensions() {
  loading.value = true;
  errorMsg.value = '';
  try {
    dimensions.value = await getFocusDimensionListApi();
  } catch {
    errorMsg.value = '维度与任务配置加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

/* ===== 维度新增 / 修改 ===== */
const dimModalOpen = ref(false);
const dimSubmitting = ref(false);
const dimForm = reactive<DimensionFormState>({
  description: '',
  dimensionCode: '',
  dimensionName: '',
  sortOrder: 0,
  status: '0',
});
const isDimEdit = computed(() => Boolean(dimForm.id));

function nextDimensionSort() {
  let max = 0;
  for (const dim of dimensions.value) {
    if ((dim.sortOrder ?? 0) > max) {
      max = dim.sortOrder ?? 0;
    }
  }
  return max + 1;
}

function openAddDimension() {
  if (!canAdd.value) {
    return;
  }
  dimForm.id = undefined;
  dimForm.dimensionCode = '';
  dimForm.dimensionName = '';
  dimForm.description = '';
  dimForm.sortOrder = nextDimensionSort();
  dimForm.status = '0';
  dimModalOpen.value = true;
}

function openEditDimension(dim: FocusDimension) {
  if (!canEdit.value) {
    return;
  }
  dimForm.id = dim.id;
  dimForm.dimensionCode = dim.dimensionCode;
  dimForm.dimensionName = dim.dimensionName;
  dimForm.description = dim.description ?? '';
  dimForm.sortOrder = dim.sortOrder ?? 0;
  dimForm.status = dim.status || '0';
  dimModalOpen.value = true;
}

async function submitDimension() {
  const code = dimForm.dimensionCode.trim();
  const name = dimForm.dimensionName.trim();
  if (!code) {
    message.warning('请填写维度编码');
    return;
  }
  if (!CODE_PATTERN.test(code)) {
    message.warning('维度编码仅支持字母、数字、连字符与下划线');
    return;
  }
  if (!name) {
    message.warning('请填写维度名称');
    return;
  }
  const payload: FocusDimensionForm = {
    description: dimForm.description.trim() || undefined,
    dimensionCode: code,
    dimensionName: name,
    sortOrder: dimForm.sortOrder,
    status: dimForm.status,
  };
  if (dimForm.id) {
    payload.id = dimForm.id;
  }
  dimSubmitting.value = true;
  try {
    if (dimForm.id) {
      await updateFocusDimensionApi(payload);
      message.success('维度已修改');
    } else {
      await addFocusDimensionApi(payload);
      message.success('维度已新增');
    }
    dimModalOpen.value = false;
    await loadDimensions();
  } finally {
    dimSubmitting.value = false;
  }
}

/* ===== 评估任务新增 / 修改 / 新建版本 ===== */
const taskModalOpen = ref(false);
const taskSubmitting = ref(false);
const taskForm = reactive<TaskFormState>({
  dimensionCode: '',
  guideText: '',
  levelCode: '',
  mode: 'add',
  resultOptions: '1,2,3,4',
  scoreRule: 'LEVEL',
  sortOrder: 0,
  sourceVersion: '',
  status: '0',
  taskCode: '',
  taskName: '',
  version: '1.0',
  weight: undefined,
});
const taskModalTitle = computed(() => TASK_MODES[taskForm.mode] ?? '评估任务');
const taskCodeEditable = computed(() => taskForm.mode === 'add');
const taskVersionEditable = computed(() => taskForm.mode !== 'edit');

function nextTaskSort(dimensionCode: string) {
  const dim = dimensions.value.find(
    (item) => item.dimensionCode === dimensionCode,
  );
  let max = 0;
  for (const task of dim?.tasks ?? []) {
    if ((task.sortOrder ?? 0) > max) {
      max = task.sortOrder ?? 0;
    }
  }
  return max + 1;
}

function suggestNextVersion(version: string) {
  const matched = /^(\d+)\.(\d+)$/.exec(version);
  if (matched) {
    return `${matched[1]}.${Number(matched[2]) + 1}`;
  }
  const numeric = Number(version);
  return Number.isFinite(numeric) ? String(numeric + 1) : `${version}.1`;
}

function fillTaskForm(task: FocusAssessTask) {
  taskForm.dimensionCode = task.dimensionCode;
  taskForm.guideText = task.guideText ?? '';
  taskForm.levelCode = task.levelCode ?? '';
  taskForm.resultOptions = task.resultOptions ?? '';
  taskForm.scoreRule = task.scoreRule ?? '';
  taskForm.sortOrder = task.sortOrder ?? 0;
  taskForm.status = task.status || '0';
  taskForm.taskCode = task.taskCode;
  taskForm.taskName = task.taskName;
  taskForm.version = task.version;
  taskForm.weight =
    task.weight === undefined || task.weight === null
      ? undefined
      : Number(task.weight);
}

function openAddTask(dim: FocusDimension) {
  if (!canAdd.value) {
    return;
  }
  taskForm.id = undefined;
  taskForm.mode = 'add';
  taskForm.dimensionCode = dim.dimensionCode;
  taskForm.taskCode = '';
  taskForm.taskName = '';
  taskForm.version = '1.0';
  taskForm.sourceVersion = '';
  taskForm.guideText = '';
  taskForm.resultOptions = '1,2,3,4';
  taskForm.scoreRule = 'LEVEL';
  taskForm.weight = undefined;
  taskForm.levelCode = '';
  taskForm.status = '0';
  taskForm.sortOrder = nextTaskSort(dim.dimensionCode);
  taskModalOpen.value = true;
}

function openEditTask(task: FocusAssessTask) {
  if (!canEdit.value) {
    return;
  }
  if (task.referenced) {
    message.warning('该任务已被评估引用，不可修改，请新建版本');
    return;
  }
  taskForm.id = task.id;
  taskForm.mode = 'edit';
  taskForm.sourceVersion = '';
  fillTaskForm(task);
  taskModalOpen.value = true;
}

function openNewVersionTask(task: FocusAssessTask) {
  if (!canAdd.value) {
    return;
  }
  taskForm.id = undefined;
  taskForm.mode = 'version';
  fillTaskForm(task);
  taskForm.sourceVersion = task.version;
  taskForm.version = suggestNextVersion(task.version);
  taskForm.status = '0';
  taskForm.sortOrder = nextTaskSort(task.dimensionCode);
  taskModalOpen.value = true;
}

async function submitTask() {
  const dimensionCode = taskForm.dimensionCode.trim();
  const taskCode = taskForm.taskCode.trim();
  const taskName = taskForm.taskName.trim();
  const version = taskForm.version.trim();
  if (!dimensionCode) {
    message.warning('请选择所属维度');
    return;
  }
  if (!taskCode) {
    message.warning('请填写任务编码');
    return;
  }
  if (!CODE_PATTERN.test(taskCode)) {
    message.warning('任务编码仅支持字母、数字、连字符与下划线');
    return;
  }
  if (!taskName) {
    message.warning('请填写任务名称');
    return;
  }
  if (!version) {
    message.warning('请填写版本');
    return;
  }
  if (!VERSION_PATTERN.test(version)) {
    message.warning('版本仅支持字母、数字、点、连字符与下划线');
    return;
  }
  const optionsText = taskForm.resultOptions.trim();
  if (optionsText) {
    const parts = optionsText.split(',').map((part) => part.trim());
    if (
      parts.some((part) => !RESULT_OPTIONS.has(part)) ||
      new Set(parts).size !== parts.length
    ) {
      message.warning('表现项选项须为 1,2,3,4 的逗号组合，且不能重复');
      return;
    }
  }
  if (
    taskForm.weight !== undefined &&
    taskForm.weight !== null &&
    (taskForm.weight < 0 || taskForm.weight > 100)
  ) {
    message.warning('权重须在 0–100 之间');
    return;
  }
  const payload: FocusAssessTaskForm = {
    dimensionCode,
    guideText: taskForm.guideText.trim() || undefined,
    levelCode: taskForm.levelCode.trim() || undefined,
    resultOptions: optionsText || undefined,
    scoreRule: taskForm.scoreRule.trim() || undefined,
    sortOrder: taskForm.sortOrder,
    status: taskForm.status,
    taskCode,
    taskName,
    version,
    weight: taskForm.weight ?? undefined,
  };
  if (taskForm.mode === 'edit' && taskForm.id) {
    payload.id = taskForm.id;
  }
  taskSubmitting.value = true;
  try {
    if (taskForm.mode === 'edit') {
      await updateFocusAssessTaskApi(payload);
      message.success('评估任务已修改');
    } else {
      await addFocusAssessTaskApi(payload);
      message.success(
        taskForm.mode === 'version'
          ? `已为 ${taskCode} 创建新版本 v${version}`
          : '评估任务已新增',
      );
    }
    taskModalOpen.value = false;
    await loadDimensions();
  } finally {
    taskSubmitting.value = false;
  }
}

onMounted(loadDimensions);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">维度与任务配置</div>
          <div class="cfg-hero__desc">
            维护评估框架的维度与评估任务（F3.1 / F3.9 /
            F12.1）；被评估明细引用的任务只读，只能以同任务编码 +
            新版本新建版本。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${dimensions.length} 个维度`" tone="blue" />
            <BaseStatusTag
              :text="`${totalTaskCount} 个评估任务`"
              tone="green"
            />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadDimensions">刷新</Button>
        </div>
      </div>

      <Alert
        message="任务被评估引用后原行不可修改；如需调整，请点击「新建版本」，原版本继续保留用于历史评估追溯。"
        show-icon
        type="info"
      />

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadDimensions">重试</Button>
        </template>
      </Alert>

      <div class="cfg-toolbar">
        <div class="cfg-toolbar__filters">
          <Input
            v-model:value="keyword"
            allow-clear
            class="cfg-search"
            placeholder="搜索维度 / 任务编码或名称"
          />
          <Select
            v-model:value="statusFilter"
            allow-clear
            class="cfg-status"
            :options="STATUS_OPTIONS"
            placeholder="全部状态"
          />
        </div>
        <Button v-if="canAdd" type="primary" @click="openAddDimension">
          新增维度
        </Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredDimensions.length > 0" class="cfg-list">
          <section
            v-for="dim in filteredDimensions"
            :key="dim.id"
            class="cfg-dim"
          >
            <header class="cfg-dim__head">
              <div class="cfg-dim__main">
                <div class="cfg-dim__meta">
                  <span class="cfg-dim__code">{{ dim.dimensionCode }}</span>
                  <h3 class="cfg-dim__title">{{ dim.dimensionName }}</h3>
                  <BaseStatusTag
                    :text="dim.status === '1' ? '停用' : '正常'"
                    :tone="dim.status === '1' ? 'orange' : 'green'"
                  />
                  <span class="cfg-dim__sub">
                    排序 {{ dim.sortOrder ?? '—' }} · 共
                    {{ dim.tasks?.length ?? 0 }} 个任务
                  </span>
                </div>
                <p v-if="dim.description" class="cfg-dim__desc">
                  {{ dim.description }}
                </p>
              </div>
              <div class="cfg-dim__actions">
                <Button v-if="canAdd" size="small" @click="openAddTask(dim)">
                  新增任务
                </Button>
                <Button
                  v-if="canEdit"
                  size="small"
                  @click="openEditDimension(dim)"
                >
                  编辑维度
                </Button>
              </div>
            </header>

            <div v-if="(dim.tasks ?? []).length > 0" class="cfg-table-wrap">
              <table class="cfg-table">
                <thead>
                  <tr>
                    <th>任务编码</th>
                    <th>任务名称</th>
                    <th>版本</th>
                    <th>指导语</th>
                    <th>权重</th>
                    <th>难度</th>
                    <th>状态</th>
                    <th>引用</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="task in dim.tasks" :key="task.id">
                    <td>
                      <span class="cfg-mono">{{ task.taskCode }}</span>
                    </td>
                    <td>{{ task.taskName }}</td>
                    <td>{{ task.version }}</td>
                    <td class="cfg-table__wrap">
                      {{ task.guideText || '—' }}
                    </td>
                    <td>{{ task.weight ?? '—' }}</td>
                    <td>{{ task.levelCode || '—' }}</td>
                    <td>
                      <BaseStatusTag
                        :text="task.status === '1' ? '停用' : '正常'"
                        :tone="task.status === '1' ? 'orange' : 'green'"
                      />
                    </td>
                    <td>
                      <BaseStatusTag
                        :text="task.referenced ? '已引用（只读）' : '未引用'"
                        :tone="task.referenced ? 'orange' : 'green'"
                      />
                    </td>
                    <td>
                      <template v-if="task.referenced">
                        <Button
                          v-if="canAdd"
                          size="small"
                          type="link"
                          @click="openNewVersionTask(task)"
                        >
                          新建版本
                        </Button>
                        <span v-else>—</span>
                      </template>
                      <template v-else>
                        <Button
                          v-if="canEdit"
                          size="small"
                          type="link"
                          @click="openEditTask(task)"
                        >
                          编辑
                        </Button>
                        <Button
                          v-if="canAdd"
                          size="small"
                          type="link"
                          @click="openNewVersionTask(task)"
                        >
                          新建版本
                        </Button>
                        <span v-if="!canEdit && !canAdd">—</span>
                      </template>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div v-else class="cfg-dim__empty">
              该维度暂无评估任务，点击「新增任务」补充任务配置。
            </div>
          </section>
        </div>
        <div v-else class="cfg-empty">
          <Empty
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            :description="
              dimensions.length > 0
                ? '没有符合筛选条件的维度或任务'
                : '暂无维度配置'
            "
          />
        </div>
      </Spin>
    </div>

    <!-- 维度新增 / 修改 -->
    <Modal
      v-model:open="dimModalOpen"
      :confirm-loading="dimSubmitting"
      :ok-text="isDimEdit ? '保存修改' : '确认新增'"
      :title="isDimEdit ? '编辑维度' : '新增维度'"
      width="560px"
      @ok="submitDimension"
    >
      <Form layout="vertical">
        <FormItem label="维度编码" required>
          <Input
            v-model:value="dimForm.dimensionCode"
            :disabled="isDimEdit"
            :maxlength="20"
            placeholder="如 S-SC（字母/数字/-/_，创建后不可修改）"
          />
        </FormItem>
        <FormItem label="维度名称" required>
          <Input
            v-model:value="dimForm.dimensionName"
            :maxlength="50"
            placeholder="如 平衡与姿势控制"
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="排序">
            <InputNumber
              v-model:value="dimForm.sortOrder"
              class="w-full"
              :max="9999"
              :min="0"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="状态">
            <Select v-model:value="dimForm.status" :options="STATUS_OPTIONS" />
          </FormItem>
        </div>
        <FormItem label="维度说明">
          <Textarea
            v-model:value="dimForm.description"
            :maxlength="500"
            placeholder="可选，最多 500 字"
            :rows="3"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 评估任务新增 / 修改 / 新建版本 -->
    <Modal
      v-model:open="taskModalOpen"
      :confirm-loading="taskSubmitting"
      :ok-text="taskForm.mode === 'edit' ? '保存修改' : '确认提交'"
      :title="taskModalTitle"
      width="760px"
      @ok="submitTask"
    >
      <Alert
        v-if="taskForm.mode === 'version'"
        class="mb-3"
        :message="`原版本 v${taskForm.sourceVersion} 保持不变；新版本 v${taskForm.version} 创建后为未引用状态，可继续编辑。`"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="所属维度" required>
            <Select
              v-model:value="taskForm.dimensionCode"
              :disabled="!taskCodeEditable"
              :options="dimensionOptions"
              option-filter-prop="label"
              placeholder="请选择维度"
              show-search
            />
          </FormItem>
          <FormItem label="任务编码" required>
            <Input
              v-model:value="taskForm.taskCode"
              :disabled="!taskCodeEditable"
              :maxlength="50"
              placeholder="如 S-SC-01"
            />
          </FormItem>
          <FormItem label="版本" required>
            <Input
              v-model:value="taskForm.version"
              :disabled="!taskVersionEditable"
              :maxlength="20"
              placeholder="如 1.0"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="任务名称" required>
            <Input
              v-model:value="taskForm.taskName"
              :maxlength="100"
              placeholder="如 平衡与姿势控制观察任务"
            />
          </FormItem>
          <FormItem label="权重（0–100）">
            <InputNumber
              v-model:value="taskForm.weight"
              class="w-full"
              :max="100"
              :min="0"
              :precision="2"
              placeholder="如 12.00"
            />
          </FormItem>
          <FormItem label="难度级别">
            <Input
              v-model:value="taskForm.levelCode"
              :maxlength="30"
              placeholder="如 L1"
            />
          </FormItem>
          <FormItem label="表现项选项">
            <Input
              v-model:value="taskForm.resultOptions"
              :maxlength="200"
              placeholder="1,2,3,4"
            />
          </FormItem>
          <FormItem label="计分规则编码">
            <Input
              v-model:value="taskForm.scoreRule"
              :maxlength="50"
              placeholder="如 LEVEL"
            />
          </FormItem>
          <FormItem label="状态">
            <Select v-model:value="taskForm.status" :options="STATUS_OPTIONS" />
          </FormItem>
          <FormItem label="排序">
            <InputNumber
              v-model:value="taskForm.sortOrder"
              class="w-full"
              :max="9999"
              :min="0"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="指导语">
            <Textarea
              v-model:value="taskForm.guideText"
              :maxlength="500"
              placeholder="可选，最多 500 字"
              :rows="2"
              show-count
            />
          </FormItem>
        </div>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.cfg-page {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-5);
}

.cfg-hero {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--base-space-5);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-xl);
}

.cfg-hero__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.cfg-hero__title {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.cfg-hero__desc {
  font-size: 13px;
  color: var(--base-muted);
}

.cfg-hero__stats {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.cfg-hero__side {
  display: flex;
  gap: var(--base-space-3);
  align-items: center;
}

.cfg-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: center;
  justify-content: space-between;
}

.cfg-toolbar__filters {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: center;
}

.cfg-search {
  width: 300px;
}

.cfg-status {
  width: 150px;
}

.cfg-list {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.cfg-dim {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.cfg-dim__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: flex-start;
  justify-content: space-between;
}

.cfg-dim__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  min-width: 0;
}

.cfg-dim__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.cfg-dim__code {
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.cfg-dim__title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.cfg-dim__sub {
  font-size: 12px;
  color: var(--base-muted);
}

.cfg-dim__desc {
  margin: 0;
  font-size: 13px;
  color: var(--base-muted);
}

.cfg-dim__actions {
  display: flex;
  gap: var(--base-space-2);
  align-items: center;
}

.cfg-table-wrap {
  overflow-x: auto;
}

.cfg-table {
  width: 100%;
  font-size: 13px;
  border-collapse: collapse;
}

.cfg-table th {
  padding: var(--base-space-2) var(--base-space-3);
  font-weight: 600;
  color: var(--base-muted);
  text-align: left;
  white-space: nowrap;
  background: var(--base-neutral-50);
  border-bottom: 1px solid var(--base-line);
}

.cfg-table td {
  padding: var(--base-space-2) var(--base-space-3);
  color: var(--base-ink);
  border-bottom: 1px solid var(--base-line);
}

.cfg-table__wrap {
  min-width: 180px;
  line-height: 1.5;
  color: var(--base-muted);
  overflow-wrap: anywhere;
}

.cfg-mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  white-space: nowrap;
}

.cfg-dim__empty {
  padding: var(--base-space-4);
  font-size: 13px;
  color: var(--base-muted);
  text-align: center;
  background: var(--base-neutral-50);
  border: 1px dashed var(--base-line);
  border-radius: var(--base-radius-md);
}

.cfg-empty {
  padding: var(--base-space-5);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}
</style>
