<script lang="ts" setup>
import type {
  FocusDimension,
  FocusGoalLibrary,
  FocusGoalLibraryForm,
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
  addFocusGoalLibraryApi,
  getFocusDimensionListApi,
  getFocusGoalLibraryListApi,
  removeFocusGoalLibraryApi,
  updateFocusGoalLibraryApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigGoalLibrary' });

interface GoalFormState {
  ageRange: string;
  baselineHint: string;
  difficulty: string;
  dimensionCode: string;
  goalDesc: string;
  id?: number | string;
  measureFreq: string;
  measureMethod: string;
  sortOrder: number;
  status: string;
  targetHint: string;
}

const STATUS_OPTIONS = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' },
];
const DIFFICULTY_OPTIONS = [
  { label: 'L1 · 基础', value: '1' },
  { label: 'L2 · 进阶', value: '2' },
  { label: 'L3 · 挑战', value: '3' },
];
const MEASURE_METHOD_OPTIONS = [
  { label: '观察量表', value: '1' },
  { label: '次数记录', value: '2' },
  { label: '测试', value: '3' },
  { label: '其他', value: '4' },
];
const DIFFICULTY_LABELS: Record<string, string> = {
  '1': 'L1 · 基础',
  '2': 'L2 · 进阶',
  '3': 'L3 · 挑战',
};
const METHOD_LABELS: Record<string, string> = {
  '1': '观察量表',
  '2': '次数记录',
  '3': '测试',
  '4': '其他',
};
const FORBIDDEN_WORDS = ['治愈', '根治', '疗效', '包治', '药到病除', '痊愈'];

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:goal:add'));
const canEdit = computed(() => hasPerm('focus:config:goal:edit'));
const canRemove = computed(() => hasPerm('focus:config:goal:remove'));

const loading = ref(false);
const errorMsg = ref('');
const goals = ref<FocusGoalLibrary[]>([]);
const dimensions = ref<FocusDimension[]>([]);

const keyword = ref('');
const dimensionFilter = ref<string | undefined>(undefined);
const ageFilter = ref<string | undefined>(undefined);
const difficultyFilter = ref<string | undefined>(undefined);
const statusFilter = ref<string | undefined>(undefined);

const dimensionOptions = computed(() =>
  dimensions.value.map((dim) => ({
    label: `${dim.dimensionCode} · ${dim.dimensionName}${dim.status === '1' ? '（停用）' : ''}`,
    value: dim.dimensionCode,
  })),
);
const ageOptions = computed(() => {
  const set = new Set<string>(['4-6', '7-9']);
  for (const goal of goals.value) {
    if (goal.ageRange) {
      set.add(goal.ageRange);
    }
  }
  return [...set].map((age) => ({ label: `${age} 岁`, value: age }));
});

const filteredGoals = computed<FocusGoalLibrary[]>(() => {
  const kw = keyword.value.trim().toLowerCase();
  return goals.value.filter((goal) => {
    if (dimensionFilter.value && goal.dimensionCode !== dimensionFilter.value) {
      return false;
    }
    if (ageFilter.value && goal.ageRange !== ageFilter.value) {
      return false;
    }
    if (difficultyFilter.value && goal.difficulty !== difficultyFilter.value) {
      return false;
    }
    if (statusFilter.value && goal.status !== statusFilter.value) {
      return false;
    }
    if (!kw) {
      return true;
    }
    return (
      goal.goalDesc.toLowerCase().includes(kw) ||
      goal.dimensionCode.toLowerCase().includes(kw) ||
      (goal.dimensionName ?? '').toLowerCase().includes(kw) ||
      (goal.baselineHint ?? '').toLowerCase().includes(kw) ||
      (goal.targetHint ?? '').toLowerCase().includes(kw) ||
      goal.measureFreq.toLowerCase().includes(kw)
    );
  });
});

const activeCount = computed(
  () => goals.value.filter((g) => g.status === '0').length,
);
const dimensionCount = computed(
  () => new Set(goals.value.map((g) => g.dimensionCode)).size,
);

async function loadData() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const [goalList, dimList] = await Promise.all([
      getFocusGoalLibraryListApi(),
      getFocusDimensionListApi().catch(() => [] as FocusDimension[]),
    ]);
    goals.value = goalList;
    dimensions.value = dimList;
  } catch {
    errorMsg.value = '目标库加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

/* ===== 新增 / 编辑 ===== */
const modalOpen = ref(false);
const submitting = ref(false);
const form = reactive<GoalFormState>({
  ageRange: '4-6',
  baselineHint: '',
  difficulty: '1',
  dimensionCode: '',
  goalDesc: '',
  measureFreq: '每周 2 次',
  measureMethod: '1',
  sortOrder: 1,
  status: '0',
  targetHint: '',
});
const isEdit = computed(() => Boolean(form.id));

function nextSortOrder() {
  let max = 0;
  for (const goal of goals.value) {
    if ((goal.sortOrder ?? 0) > max) {
      max = goal.sortOrder ?? 0;
    }
  }
  return max + 1;
}

function openAdd() {
  if (!canAdd.value) {
    return;
  }
  form.id = undefined;
  form.dimensionCode =
    dimensions.value.find((d) => d.status === '0')?.dimensionCode ?? '';
  form.ageRange = '4-6';
  form.difficulty = '1';
  form.goalDesc = '';
  form.baselineHint = '';
  form.targetHint = '';
  form.measureMethod = '1';
  form.measureFreq = '每周 2 次';
  form.status = '0';
  form.sortOrder = nextSortOrder();
  modalOpen.value = true;
}

function openEdit(goal: FocusGoalLibrary) {
  if (!canEdit.value) {
    return;
  }
  form.id = goal.id;
  form.dimensionCode = goal.dimensionCode;
  form.ageRange = goal.ageRange;
  form.difficulty = goal.difficulty;
  form.goalDesc = goal.goalDesc;
  form.baselineHint = goal.baselineHint ?? '';
  form.targetHint = goal.targetHint ?? '';
  form.measureMethod = goal.measureMethod;
  form.measureFreq = goal.measureFreq;
  form.status = goal.status || '0';
  form.sortOrder = goal.sortOrder ?? 0;
  modalOpen.value = true;
}

function findForbidden(text: string) {
  return FORBIDDEN_WORDS.find((word) => text.includes(word));
}

function validateForm(): string | undefined {
  if (!form.dimensionCode) {
    return '请选择所属维度';
  }
  const dim = dimensions.value.find(
    (d) => d.dimensionCode === form.dimensionCode,
  );
  if (dim && dim.status === '1') {
    const original = goals.value.find((g) => g.id === form.id);
    if (!isEdit.value || original?.dimensionCode !== form.dimensionCode) {
      return '所属维度已停用，不可新增或调整到该维度';
    }
  }
  if (!form.ageRange.trim()) {
    return '请填写年龄段';
  }
  if (!form.goalDesc.trim()) {
    return '请填写目标描述（SMART）';
  }
  if (!form.measureFreq.trim()) {
    return '请填写评量频次';
  }
  const texts = [
    form.goalDesc,
    form.baselineHint,
    form.targetHint,
    form.measureFreq,
  ];
  for (const text of texts) {
    const hit = findForbidden(text);
    if (hit) {
      return `文本包含医疗化禁用词「${hit}」，请改为功能性 / 教育性描述`;
    }
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const payload: FocusGoalLibraryForm = {
    ageRange: form.ageRange.trim(),
    baselineHint: form.baselineHint.trim() || undefined,
    difficulty: form.difficulty,
    dimensionCode: form.dimensionCode,
    goalDesc: form.goalDesc.trim(),
    measureFreq: form.measureFreq.trim(),
    measureMethod: form.measureMethod,
    sortOrder: form.sortOrder,
    status: form.status,
    targetHint: form.targetHint.trim() || undefined,
  };
  if (form.id) {
    payload.id = form.id;
  }
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusGoalLibraryApi(payload);
      message.success('目标库条目已修改');
    } else {
      await addFocusGoalLibraryApi(payload);
      message.success('目标库条目已新增');
    }
    modalOpen.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

/* ===== 删除（逻辑删除） ===== */
function confirmRemove(goal: FocusGoalLibrary) {
  if (!canRemove.value) {
    return;
  }
  Modal.confirm({
    content: `删除后该目标不再出现在目标库中（历史计划中的目标不受影响）。确定删除「${goal.goalDesc.slice(0, 30)}${goal.goalDesc.length > 30 ? '…' : ''}」吗？`,
    okButtonProps: { danger: true },
    okText: '确认删除',
    title: '删除目标库条目',
    async onOk() {
      await removeFocusGoalLibraryApi(goal.id);
      message.success('目标库条目已删除');
      await loadData();
    },
  });
}

function resetFilters() {
  keyword.value = '';
  dimensionFilter.value = undefined;
  ageFilter.value = undefined;
  difficultyFilter.value = undefined;
  statusFilter.value = undefined;
}

onMounted(loadData);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">目标库配置</div>
          <div class="cfg-hero__desc">
            维护 IEP / IRP 长期与短期目标的参考库（F4.4 / F4.12 /
            F12.3），按维度、年龄段与难度分层；目标文本自动进行医疗化禁用词校验，删除为逻辑删除。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${goals.length} 条目标`" tone="blue" />
            <BaseStatusTag :text="`${activeCount} 条启用`" tone="green" />
            <BaseStatusTag
              :text="`覆盖 ${dimensionCount} 个维度`"
              tone="purple"
            />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadData">刷新</Button>
        </div>
      </div>

      <Alert
        message="目标描述、基线提示、目标提示与评量频次不得包含「治愈 / 根治 / 疗效 / 包治 / 药到病除 / 痊愈」等医疗化禁用词；删除仅做逻辑删除，不影响历史计划。"
        show-icon
        type="info"
      />

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadData">重试</Button>
        </template>
      </Alert>

      <div class="cfg-toolbar">
        <div class="cfg-toolbar__filters">
          <Input
            v-model:value="keyword"
            allow-clear
            class="cfg-search"
            placeholder="搜索目标描述 / 提示 / 频次"
          />
          <Select
            v-model:value="dimensionFilter"
            allow-clear
            class="cfg-filter"
            :options="dimensionOptions"
            option-filter-prop="label"
            placeholder="全部维度"
            show-search
          />
          <Select
            v-model:value="ageFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="ageOptions"
            placeholder="全年龄段"
          />
          <Select
            v-model:value="difficultyFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="DIFFICULTY_OPTIONS"
            placeholder="全部难度"
          />
          <Select
            v-model:value="statusFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="STATUS_OPTIONS"
            placeholder="全部状态"
          />
          <Button @click="resetFilters">重置</Button>
        </div>
        <Button v-if="canAdd" type="primary" @click="openAdd">
          新增目标
        </Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredGoals.length > 0" class="cfg-card">
          <div class="cfg-table-wrap">
            <table class="cfg-table">
              <thead>
                <tr>
                  <th>维度</th>
                  <th>年龄段</th>
                  <th>难度</th>
                  <th>目标描述（SMART）</th>
                  <th>基线与目标提示</th>
                  <th>评量方法 / 频次</th>
                  <th>状态</th>
                  <th>排序</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="goal in filteredGoals" :key="goal.id">
                  <td>
                    <div class="cfg-dim-cell">
                      <span class="cfg-code">{{ goal.dimensionCode }}</span>
                      <span class="cfg-dim-name">
                        {{ goal.dimensionName || '—' }}
                      </span>
                    </div>
                  </td>
                  <td class="cfg-nowrap">{{ goal.ageRange }} 岁</td>
                  <td class="cfg-nowrap">
                    {{ DIFFICULTY_LABELS[goal.difficulty] || goal.difficulty }}
                  </td>
                  <td class="cfg-desc">{{ goal.goalDesc }}</td>
                  <td class="cfg-wrap">
                    <div>基线：{{ goal.baselineHint || '—' }}</div>
                    <div>目标：{{ goal.targetHint || '—' }}</div>
                  </td>
                  <td class="cfg-nowrap">
                    <div class="cfg-method">
                      {{
                        METHOD_LABELS[goal.measureMethod] || goal.measureMethod
                      }}
                    </div>
                    <div class="cfg-muted">{{ goal.measureFreq }}</div>
                  </td>
                  <td class="cfg-nowrap">
                    <BaseStatusTag
                      :text="goal.status === '1' ? '停用' : '正常'"
                      :tone="goal.status === '1' ? 'orange' : 'green'"
                    />
                  </td>
                  <td>{{ goal.sortOrder ?? '—' }}</td>
                  <td class="cfg-nowrap">
                    <Button
                      v-if="canEdit"
                      size="small"
                      type="link"
                      @click="openEdit(goal)"
                    >
                      编辑
                    </Button>
                    <Button
                      v-if="canRemove"
                      danger
                      size="small"
                      type="link"
                      @click="confirmRemove(goal)"
                    >
                      删除
                    </Button>
                    <span v-if="!canEdit && !canRemove">—</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
        <div v-else class="cfg-empty">
          <Empty
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            :description="
              goals.length > 0 ? '没有符合筛选条件的目标' : '暂无目标库配置'
            "
          />
        </div>
      </Spin>
    </div>

    <!-- 目标库新增 / 修改 -->
    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="isEdit ? '保存修改' : '确认新增'"
      :title="isEdit ? '编辑目标库条目' : '新增目标库条目'"
      width="760px"
      @ok="submitForm"
    >
      <Alert
        class="mb-3"
        message="同维度下目标描述不可重复；停用维度不可新增或调整进入；文本禁止出现医疗化 / 诊断化禁用词（40022）。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="所属维度" required>
            <Select
              v-model:value="form.dimensionCode"
              :options="dimensionOptions"
              option-filter-prop="label"
              placeholder="请选择维度"
              show-search
            />
          </FormItem>
          <FormItem label="年龄段" required>
            <Input
              v-model:value="form.ageRange"
              :maxlength="20"
              placeholder="如 4-6 / 7-9"
            />
          </FormItem>
          <FormItem label="难度" required>
            <Select
              v-model:value="form.difficulty"
              :options="DIFFICULTY_OPTIONS"
            />
          </FormItem>
        </div>
        <FormItem label="目标描述（SMART）" required>
          <Textarea
            v-model:value="form.goalDesc"
            :maxlength="500"
            placeholder="如：能在 5 分钟内独立完成 3 道找不同任务"
            :rows="3"
            show-count
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="基线提示">
            <Input
              v-model:value="form.baselineHint"
              :maxlength="200"
              placeholder="可选，如：当前完成 1 道"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="目标提示">
            <Input
              v-model:value="form.targetHint"
              :maxlength="200"
              placeholder="可选，如：月底完成 3 道"
            />
          </FormItem>
          <FormItem label="评量方法" required>
            <Select
              v-model:value="form.measureMethod"
              :options="MEASURE_METHOD_OPTIONS"
            />
          </FormItem>
          <FormItem label="评量频次" required>
            <Input
              v-model:value="form.measureFreq"
              :maxlength="50"
              placeholder="如 每周 2 次"
            />
          </FormItem>
          <FormItem label="状态">
            <Select v-model:value="form.status" :options="STATUS_OPTIONS" />
          </FormItem>
          <FormItem label="排序">
            <InputNumber
              v-model:value="form.sortOrder"
              class="w-full"
              :max="9999"
              :min="0"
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
  width: 240px;
}

.cfg-filter {
  width: 200px;
}

.cfg-filter-sm {
  width: 126px;
}

.cfg-card {
  padding: var(--base-space-2);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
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
  vertical-align: top;
  color: var(--base-ink);
  border-bottom: 1px solid var(--base-line);
}

.cfg-dim-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 110px;
}

.cfg-code {
  width: fit-content;
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.cfg-dim-name {
  font-size: 12px;
  color: var(--base-muted);
}

.cfg-nowrap {
  white-space: nowrap;
}

.cfg-desc {
  min-width: 220px;
  line-height: 1.5;
}

.cfg-wrap {
  min-width: 170px;
  line-height: 1.6;
  color: var(--base-muted);
  overflow-wrap: anywhere;
}

.cfg-method {
  font-weight: 500;
  color: var(--base-ink);
}

.cfg-muted {
  font-size: 12px;
  color: var(--base-muted);
}

.cfg-empty {
  padding: var(--base-space-5);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}
</style>
