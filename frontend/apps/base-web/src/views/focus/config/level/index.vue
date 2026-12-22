<script lang="ts" setup>
import type { FocusDimension } from '#/api/focus/config';
import type {
  FocusLevelForm,
  FocusLevel as FocusLevelRow,
} from '#/api/focus/training';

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

import { getFocusDimensionListApi } from '#/api/focus/config';
import {
  addFocusLevelApi,
  changeFocusLevelStatusApi,
  getFocusLevelListApi,
  updateFocusLevelApi,
} from '#/api/focus/training';

defineOptions({ name: 'FocusConfigLevel' });

interface LevelFormState {
  ageRange: string;
  assetVersion: string;
  difficulty: string;
  dimensions: string[];
  durationSec: number;
  gameType: string;
  id?: number | string;
  levelCode: string;
  levelName: string;
  playDesc: string;
  remark: string;
  sortOrder: number;
  status: string;
}

const STATUS_OPTIONS = [
  { label: '上架', value: '1' },
  { label: '下架', value: '0' },
];
const DIFFICULTY_OPTIONS = [
  { label: 'L1 · 基础', value: '1' },
  { label: 'L2 · 进阶', value: '2' },
  { label: 'L3 · 挑战', value: '3' },
];
const DIFFICULTY_LABELS: Record<string, string> = {
  '1': 'L1 · 基础',
  '2': 'L2 · 进阶',
  '3': 'L3 · 挑战',
};
const GAME_TYPE_OPTIONS = [
  { label: '找一找（find_symbol）', value: 'find_symbol' },
  { label: '记忆方格（memory_grid）', value: 'memory_grid' },
  { label: '舒尔特方格（schulte_grid）', value: 'schulte_grid' },
  { label: '听音辨图（sound_match）', value: 'sound_match' },
  { label: '节奏红绿灯（go_nogo）', value: 'go_nogo' },
];
const GAME_TYPE_LABELS: Record<string, string> = {
  find_symbol: '找一找',
  go_nogo: '节奏红绿灯',
  memory_grid: '记忆方格',
  schulte_grid: '舒尔特方格',
  sound_match: '听音辨图',
  '2d_touch': '找一找（旧）',
  eye: '眼动（旧）',
  tablet: '平板（旧）',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:level:add'));
const canEdit = computed(() => hasPerm('focus:config:level:edit'));
const canStatus = computed(() => hasPerm('focus:config:level:status'));

const loading = ref(false);
const errorMsg = ref('');
const levels = ref<FocusLevelRow[]>([]);
const dimensions = ref<FocusDimension[]>([]);

const keyword = ref('');
const difficultyFilter = ref<string | undefined>(undefined);
const statusFilter = ref<string | undefined>(undefined);
const gameTypeFilter = ref<string | undefined>(undefined);

const dimensionOptions = computed(() =>
  dimensions.value
    .filter((d) => d.status === '0')
    .map((dim) => ({
      label: `${dim.dimensionCode} · ${dim.dimensionName}`,
      value: dim.dimensionCode,
    })),
);

const filteredLevels = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return levels.value.filter((level) => {
    if (difficultyFilter.value && level.difficulty !== difficultyFilter.value) {
      return false;
    }
    if (statusFilter.value && level.status !== statusFilter.value) {
      return false;
    }
    if (gameTypeFilter.value && level.gameType !== gameTypeFilter.value) {
      return false;
    }
    if (!kw) {
      return true;
    }
    return (
      level.levelCode.toLowerCase().includes(kw) ||
      level.levelName.toLowerCase().includes(kw) ||
      (level.dimensions ?? '').toLowerCase().includes(kw) ||
      (level.dimensionName ?? '').toLowerCase().includes(kw) ||
      (level.playDesc ?? '').toLowerCase().includes(kw)
    );
  });
});

const onlineCount = computed(
  () => levels.value.filter((l) => l.status === '1').length,
);

async function loadData() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const [levelList, dimList] = await Promise.all([
      getFocusLevelListApi(),
      getFocusDimensionListApi().catch(() => [] as FocusDimension[]),
    ]);
    levels.value = levelList;
    dimensions.value = dimList;
  } catch {
    errorMsg.value = '关卡库加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

/* ===== 新增 / 编辑 ===== */
const modalOpen = ref(false);
const submitting = ref(false);
const form = reactive<LevelFormState>({
  ageRange: '4-9',
  assetVersion: 'v1',
  difficulty: '1',
  dimensions: [],
  durationSec: 180,
  gameType: 'find_symbol',
  levelCode: '',
  levelName: '',
  playDesc: '',
  remark: '',
  sortOrder: 0,
  status: '1',
});
const isEdit = computed(() => Boolean(form.id));

function nextSortOrder() {
  let max = 0;
  for (const level of levels.value) {
    if ((level.sortOrder ?? 0) > max) {
      max = level.sortOrder ?? 0;
    }
  }
  return max + 1;
}

function openAdd() {
  if (!canAdd.value) {
    return;
  }
  form.id = undefined;
  form.levelCode = '';
  form.levelName = '';
  form.dimensions = [];
  form.difficulty = '1';
  form.playDesc = '';
  form.durationSec = 180;
  form.ageRange = '4-9';
  form.assetVersion = 'v1';
  form.gameType = 'find_symbol';
  form.status = '1';
  form.sortOrder = nextSortOrder();
  form.remark = '';
  modalOpen.value = true;
}

function openEdit(level: FocusLevelRow) {
  if (!canEdit.value) {
    return;
  }
  form.id = level.id;
  form.levelCode = level.levelCode;
  form.levelName = level.levelName;
  form.dimensions = (level.dimensions ?? '')
    .split(',')
    .map((d) => d.trim())
    .filter(Boolean);
  form.difficulty = level.difficulty || '1';
  form.playDesc = level.playDesc ?? '';
  form.durationSec = level.durationSec ?? 180;
  form.ageRange = level.ageRange ?? '';
  form.assetVersion = level.assetVersion || 'v1';
  form.gameType = level.gameType || 'find_symbol';
  form.status = level.status || '1';
  form.sortOrder = level.sortOrder ?? 0;
  form.remark = level.remark ?? '';
  modalOpen.value = true;
}

function validateForm(): string | undefined {
  const code = form.levelCode.trim();
  if (!code) {
    return '请填写关卡编码';
  }
  if (!/^[A-Za-z0-9_-]+$/.test(code) || code.length > 30) {
    return '关卡编码仅支持字母、数字、下划线与中划线，长度不超过 30';
  }
  if (!form.levelName.trim()) {
    return '请填写关卡名称';
  }
  if (form.levelName.trim().length > 50) {
    return '关卡名称不超过 50 个字符';
  }
  if (form.dimensions.length === 0) {
    return '请至少选择一个目标维度';
  }
  if (form.playDesc.length > 500) {
    return '玩法说明不超过 500 个字符';
  }
  if (
    !Number.isInteger(form.durationSec) ||
    form.durationSec < 10 ||
    form.durationSec > 1800
  ) {
    return '单次时长需为 10 ~ 1800 秒的整数';
  }
  if ((form.ageRange ?? '').length > 20) {
    return '适用年龄不超过 20 个字符';
  }
  if (
    !/^[A-Za-z0-9._-]+$/.test(form.assetVersion.trim()) ||
    form.assetVersion.trim().length > 20
  ) {
    return '资源版本仅支持字母、数字、点、下划线、中划线，长度不超过 20';
  }
  if (form.remark.length > 200) {
    return '备注不超过 200 个字符';
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const payload: FocusLevelForm = {
    ageRange: form.ageRange.trim() || undefined,
    assetVersion: form.assetVersion.trim() || 'v1',
    difficulty: form.difficulty,
    dimensions: form.dimensions.join(','),
    durationSec: form.durationSec,
    gameType: form.gameType,
    levelCode: form.levelCode.trim(),
    levelName: form.levelName.trim(),
    playDesc: form.playDesc.trim() || undefined,
    remark: form.remark.trim() || undefined,
    sortOrder: form.sortOrder,
    status: form.status,
  };
  if (form.id) {
    payload.id = form.id;
  }
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusLevelApi(payload);
      message.success('关卡已修改');
    } else {
      await addFocusLevelApi(payload);
      message.success('关卡已新增');
    }
    modalOpen.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

/* ===== 上下架 ===== */
function confirmToggleStatus(level: FocusLevelRow) {
  if (!canStatus.value) {
    return;
  }
  const next = level.status === '1' ? '0' : '1';
  const actionText = next === '1' ? '上架' : '下架';
  Modal.confirm({
    content:
      next === '0'
        ? `下架后该关卡不可再被新训练计划项选择，已关联的历史计划项不受影响。确定下架「${level.levelName}」吗？`
        : `上架后该关卡可被训练计划项选择。确定上架「${level.levelName}」吗？`,
    okText: `确认${actionText}`,
    title: `${actionText}关卡`,
    async onOk() {
      await changeFocusLevelStatusApi(level.id, next);
      message.success(`关卡已${actionText}`);
      await loadData();
    },
  });
}

function resetFilters() {
  keyword.value = '';
  difficultyFilter.value = undefined;
  statusFilter.value = undefined;
  gameTypeFilter.value = undefined;
}

onMounted(loadData);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">关卡库</div>
          <div class="cfg-hero__desc">
            维护游戏化训练关卡（F5.1），关卡关联训练科目、目标维度、难度与训练工具；儿童端按所选训练工具进入对应玩法。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${levels.length} 个关卡`" tone="blue" />
            <BaseStatusTag :text="`${onlineCount} 个上架`" tone="green" />
            <BaseStatusTag
              :text="`${gameTypeFilter ? '已筛选形态' : '5 类训练工具'}`"
              tone="purple"
            />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadData">刷新</Button>
        </div>
      </div>

      <Alert
        message="关卡编码租户内唯一；关联维度须为当前机构已启用的评估维度；下架后不可新增或切换到该关卡，历史训练计划项仍保留。"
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
            placeholder="搜索关卡编码 / 名称 / 维度 / 玩法"
          />
          <Select
            v-model:value="difficultyFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="DIFFICULTY_OPTIONS"
            placeholder="全部难度"
          />
          <Select
            v-model:value="gameTypeFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="GAME_TYPE_OPTIONS"
            placeholder="全部训练工具"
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
          新增关卡
        </Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredLevels.length > 0" class="cfg-card">
          <div class="cfg-table-wrap">
            <table class="cfg-table cfg-table--level">
              <colgroup>
                <col style="width: 74px" />
                <col style="width: 128px" />
                <col style="width: 128px" />
                <col style="width: 70px" />
                <col />
                <col style="width: 86px" />
                <col style="width: 96px" />
                <col style="width: 70px" />
                <col style="width: 48px" />
                <col style="width: 102px" />
              </colgroup>
              <thead>
                <tr>
                  <th>关卡编码</th>
                  <th>关卡名称</th>
                  <th>目标维度</th>
                  <th>难度</th>
                  <th>玩法说明</th>
                  <th>时长 / 年龄</th>
                  <th>训练工具 / 版本</th>
                  <th>状态</th>
                  <th>排序</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="level in filteredLevels" :key="level.id">
                  <td>
                    <span class="cfg-code">{{ level.levelCode }}</span>
                  </td>
                  <td class="cfg-nowrap">{{ level.levelName }}</td>
                  <td class="cfg-wrap">
                    <div>{{ level.dimensionName || '—' }}</div>
                    <div class="cfg-muted">{{ level.dimensions || '—' }}</div>
                  </td>
                  <td class="cfg-nowrap">
                    {{
                      DIFFICULTY_LABELS[level.difficulty ?? ''] ??
                      level.difficulty ??
                      '—'
                    }}
                  </td>
                  <td class="cfg-desc">{{ level.playDesc || '—' }}</td>
                  <td class="cfg-nowrap">
                    <div>{{ level.durationSec ?? '—' }} 秒</div>
                    <div class="cfg-muted">
                      {{ level.ageRange ? `${level.ageRange} 岁` : '—' }}
                    </div>
                  </td>
                  <td class="cfg-nowrap">
                    <div>
                      {{
                        GAME_TYPE_LABELS[level.gameType ?? ''] ??
                        level.gameType ??
                        '—'
                      }}
                    </div>
                    <div class="cfg-muted">
                      {{ level.assetVersion || 'v1' }}
                    </div>
                  </td>
                  <td class="cfg-nowrap">
                    <BaseStatusTag
                      :text="level.status === '1' ? '上架' : '下架'"
                      :tone="level.status === '1' ? 'green' : 'orange'"
                    />
                  </td>
                  <td>{{ level.sortOrder ?? '—' }}</td>
                  <td class="cfg-nowrap">
                    <Button
                      v-if="canEdit"
                      size="small"
                      type="link"
                      @click="openEdit(level)"
                    >
                      编辑
                    </Button>
                    <Button
                      v-if="canStatus"
                      size="small"
                      type="link"
                      @click="confirmToggleStatus(level)"
                    >
                      {{ level.status === '1' ? '下架' : '上架' }}
                    </Button>
                    <span v-if="!canEdit && !canStatus">—</span>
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
              levels.length > 0 ? '没有符合筛选条件的关卡' : '暂无关卡配置'
            "
          />
        </div>
      </Spin>
    </div>

    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="isEdit ? '保存修改' : '确认新增'"
      :title="isEdit ? '编辑关卡' : '新增关卡'"
      width="760px"
      @ok="submitForm"
    >
      <Alert
        class="mb-3"
        message="关卡编码创建后仍可修改但须租户内唯一；修改时切换关卡维度会校验维度有效性；下架后不可被新计划项选择。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem label="关卡编码" required>
            <Input
              v-model:value="form.levelCode"
              :disabled="isEdit"
              :maxlength="30"
              placeholder="如 LV-SCHULTE-01"
            />
          </FormItem>
          <FormItem label="关卡名称" required>
            <Input
              v-model:value="form.levelName"
              :maxlength="50"
              placeholder="如 舒尔特方格·数字小火车"
            />
          </FormItem>
          <FormItem label="难度" required>
            <Select
              v-model:value="form.difficulty"
              :options="DIFFICULTY_OPTIONS"
            />
          </FormItem>
          <FormItem label="训练工具" required>
            <Select
              v-model:value="form.gameType"
              :options="GAME_TYPE_OPTIONS"
            />
          </FormItem>
        </div>
        <FormItem label="目标维度" required>
          <Select
            v-model:value="form.dimensions"
            mode="multiple"
            :options="dimensionOptions"
            option-filter-prop="label"
            placeholder="请选择 1 个或多个维度"
            show-search
          />
        </FormItem>
        <FormItem label="玩法说明">
          <Textarea
            v-model:value="form.playDesc"
            :maxlength="500"
            placeholder="如：按 1→25 顺序点击数字，记录完成时长与正确率"
            :rows="2"
            show-count
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem label="单次时长（秒）" required>
            <InputNumber
              v-model:value="form.durationSec"
              class="w-full"
              :max="1800"
              :min="10"
              :step="10"
            />
          </FormItem>
          <FormItem label="适用年龄">
            <Input
              v-model:value="form.ageRange"
              :maxlength="20"
              placeholder="如 4-9"
            />
          </FormItem>
          <FormItem label="资源版本">
            <Input
              v-model:value="form.assetVersion"
              :maxlength="20"
              placeholder="如 v1"
            />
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
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-3" label="备注">
            <Input
              v-model:value="form.remark"
              :maxlength="200"
              placeholder="可选"
            />
          </FormItem>
          <FormItem label="状态">
            <Select v-model:value="form.status" :options="STATUS_OPTIONS" />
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
  padding: 8px 10px;
  font-weight: 600;
  color: var(--base-muted);
  text-align: left;
  white-space: nowrap;
  background: var(--base-neutral-50);
  border-bottom: 1px solid var(--base-line);
}

.cfg-table td {
  padding: 8px 10px;
  vertical-align: top;
  color: var(--base-ink);
  border-bottom: 1px solid var(--base-line);
}

.cfg-code {
  display: inline-block;
  width: fit-content;
  white-space: nowrap;
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.cfg-nowrap {
  white-space: nowrap;
}

.cfg-desc {
  min-width: 200px;
  line-height: 1.5;
}

.cfg-table--level {
  table-layout: fixed;
}

.cfg-table--level .cfg-desc,
.cfg-table--level .cfg-wrap {
  min-width: 0;
}

.cfg-wrap {
  min-width: 150px;
  line-height: 1.6;
  overflow-wrap: anywhere;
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
