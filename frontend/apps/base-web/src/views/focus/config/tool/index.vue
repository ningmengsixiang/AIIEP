<script lang="ts" setup>
import type { FocusSubject, FocusTrainTool } from '#/api/focus/config';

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
  addFocusTrainToolApi,
  changeFocusTrainToolStatusApi,
  getFocusSubjectListApi,
  getFocusTrainToolListApi,
  updateFocusTrainToolApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigTool' });

interface ToolFormState {
  id?: number | string;
  playGuide: string;
  sortOrder: number;
  status: string;
  subjectCode: string;
  toolCode: string;
  toolName: string;
  trainHint: string;
}

const STATUS_OPTIONS = [
  { label: '启用', value: '1' },
  { label: '停用', value: '0' },
];
const TOOL_CODE_OPTIONS = [
  { label: '找一找（find_symbol）', value: 'find_symbol' },
  { label: '记忆方格（memory_grid）', value: 'memory_grid' },
  { label: '舒尔特方格（schulte_grid）', value: 'schulte_grid' },
  { label: '听音辨图（sound_match）', value: 'sound_match' },
  { label: '节奏红绿灯（go_nogo）', value: 'go_nogo' },
];
const TOOL_CODE_LABELS: Record<string, string> = {
  find_symbol: '找一找',
  go_nogo: '节奏红绿灯',
  memory_grid: '记忆方格',
  schulte_grid: '舒尔特方格',
  sound_match: '听音辨图',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:tool:add'));
const canEdit = computed(() => hasPerm('focus:config:tool:edit'));
const canStatus = computed(() => hasPerm('focus:config:tool:status'));

const loading = ref(false);
const errorMsg = ref('');
const tools = ref<FocusTrainTool[]>([]);
const subjects = ref<FocusSubject[]>([]);
const keyword = ref('');
const subjectFilter = ref<string | undefined>(undefined);
const statusFilter = ref<string | undefined>(undefined);

const subjectOptions = computed(() =>
  subjects.value
    .filter((item) => item.status === '1')
    .map((item) => ({
      label: `${item.subjectName}（${item.subjectCode}）`,
      value: item.subjectCode,
    })),
);
const subjectMap = computed(() => {
  const map = new Map<string, FocusSubject>();
  for (const item of subjects.value) {
    map.set(item.subjectCode, item);
  }
  return map;
});
const filteredTools = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return tools.value.filter((item) => {
    if (subjectFilter.value && item.subjectCode !== subjectFilter.value) return false;
    if (statusFilter.value && item.status !== statusFilter.value) return false;
    if (!kw) return true;
    const subjectName = subjectMap.value.get(item.subjectCode)?.subjectName ?? '';
    return (
      item.toolCode.toLowerCase().includes(kw) ||
      item.toolName.toLowerCase().includes(kw) ||
      item.subjectCode.toLowerCase().includes(kw) ||
      subjectName.toLowerCase().includes(kw) ||
      (item.trainHint ?? '').toLowerCase().includes(kw)
    );
  });
});
const activeCount = computed(
  () => tools.value.filter((item) => item.status === '1').length,
);
const linkedSubjectCount = computed(
  () => new Set(tools.value.map((item) => item.subjectCode)).size,
);

async function loadData() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const [toolList, subjectList] = await Promise.all([
      getFocusTrainToolListApi(),
      getFocusSubjectListApi().catch(() => [] as FocusSubject[]),
    ]);
    tools.value = toolList;
    subjects.value = subjectList;
  } catch {
    errorMsg.value = '训练工具库加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

const modalOpen = ref(false);
const submitting = ref(false);
const form = reactive<ToolFormState>({
  playGuide: '',
  sortOrder: 0,
  status: '1',
  subjectCode: '',
  toolCode: '',
  toolName: '',
  trainHint: '',
});
const isEdit = computed(() => Boolean(form.id));

function nextSortOrder() {
  return tools.value.reduce((max, item) => Math.max(max, item.sortOrder ?? 0), 0) + 1;
}

function openAdd() {
  if (!canAdd.value) return;
  form.id = undefined;
  form.toolCode = '';
  form.toolName = '';
  form.subjectCode = subjects.value.find((item) => item.status === '1')?.subjectCode ?? '';
  form.playGuide = '';
  form.trainHint = '';
  form.sortOrder = nextSortOrder();
  form.status = '1';
  modalOpen.value = true;
}

function openEdit(item: FocusTrainTool) {
  if (!canEdit.value) return;
  form.id = item.id;
  form.toolCode = item.toolCode;
  form.toolName = item.toolName;
  form.subjectCode = item.subjectCode;
  form.playGuide = item.playGuide ?? '';
  form.trainHint = item.trainHint ?? '';
  form.sortOrder = item.sortOrder ?? 0;
  form.status = item.status || '1';
  modalOpen.value = true;
}

function validateForm() {
  const code = form.toolCode.trim();
  if (!code) return '请填写工具编码';
  if (!/^[A-Za-z0-9_-]+$/.test(code) || code.length > 30) {
    return '工具编码仅支持字母、数字、下划线与中划线，长度不超过 30';
  }
  if (!form.toolName.trim()) return '请填写工具名称';
  if (form.toolName.trim().length > 50) return '工具名称不超过 50 个字符';
  if (!form.subjectCode) return '请选择所属科目';
  if ((form.playGuide ?? '').length > 500) return '玩法指引不超过 500 个字符';
  if ((form.trainHint ?? '').length > 200) return '教师提示不超过 200 个字符';
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const payload = {
    id: form.id,
    playGuide: form.playGuide.trim() || undefined,
    sortOrder: form.sortOrder,
    status: form.status,
    subjectCode: form.subjectCode,
    toolCode: form.toolCode.trim(),
    toolName: form.toolName.trim(),
    trainHint: form.trainHint.trim() || undefined,
  };
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusTrainToolApi(payload);
      message.success('训练工具已修改');
    } else {
      await addFocusTrainToolApi(payload);
      message.success('训练工具已新增');
    }
    modalOpen.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

function confirmToggleStatus(item: FocusTrainTool) {
  if (!canStatus.value) return;
  const next = item.status === '1' ? '0' : '1';
  const actionText = next === '1' ? '启用' : '停用';
  Modal.confirm({
    content:
      next === '0'
        ? `停用后该训练工具不再向新关卡开放选择，已关联的历史关卡与训练记录不受影响。确定停用「${item.toolName}」吗？`
        : `启用后该训练工具可在关卡配置中使用。确定启用「${item.toolName}」吗？`,
    okText: `确认${actionText}`,
    title: `${actionText}训练工具`,
    async onOk() {
      await changeFocusTrainToolStatusApi(item.id, next);
      message.success(`训练工具已${actionText}`);
      await loadData();
    },
  });
}

function resetFilters() {
  keyword.value = '';
  subjectFilter.value = undefined;
  statusFilter.value = undefined;
}

onMounted(loadData);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">训练工具库</div>
          <div class="cfg-hero__desc">
            维护儿童端可用的训练工具及其互动玩法，工具与训练科目、关卡和训练计划相互关联，支持按科目快速筛选。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${tools.length} 个工具`" tone="blue" />
            <BaseStatusTag :text="`${activeCount} 个启用`" tone="green" />
            <BaseStatusTag :text="`关联 ${linkedSubjectCount} 个科目`" tone="purple" />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadData">刷新</Button>
        </div>
      </div>

      <Alert
        message="工具编码租户内唯一；其中 find_symbol、memory_grid、schulte_grid、sound_match、go_nogo 已与儿童端互动玩法一一对应，新增或启停工具后可在关卡库中选用。"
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
            placeholder="搜索工具编码 / 名称 / 科目"
          />
          <Select
            v-model:value="subjectFilter"
            allow-clear
            class="cfg-filter-md"
            :options="subjectOptions"
            option-filter-prop="label"
            placeholder="全部科目"
            show-search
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
        <Button v-if="canAdd" type="primary" @click="openAdd">新增训练工具</Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredTools.length > 0" class="cfg-card">
          <div class="cfg-table-wrap">
            <table class="cfg-table">
              <colgroup>
                <col style="width: 140px" />
                <col style="width: 150px" />
                <col style="width: 160px" />
                <col />
                <col style="width: 200px" />
                <col style="width: 64px" />
                <col style="width: 70px" />
                <col style="width: 110px" />
              </colgroup>
              <thead>
                <tr>
                  <th>工具编码</th>
                  <th>工具名称</th>
                  <th>所属科目</th>
                  <th>玩法指引</th>
                  <th>教师提示</th>
                  <th>排序</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in filteredTools" :key="item.id">
                  <td>
                    <span class="cfg-code">{{ item.toolCode }}</span>
                    <div class="cfg-muted cfg-mt-1">
                      {{ TOOL_CODE_LABELS[item.toolCode] ?? '自定义工具' }}
                    </div>
                  </td>
                  <td class="cfg-nowrap">{{ item.toolName }}</td>
                  <td class="cfg-wrap">
                    <div>{{ subjectMap.get(item.subjectCode)?.subjectName ?? '—' }}</div>
                    <div class="cfg-muted">{{ item.subjectCode || '—' }}</div>
                  </td>
                  <td class="cfg-desc">{{ item.playGuide || '—' }}</td>
                  <td class="cfg-wrap cfg-desc-sm">{{ item.trainHint || '—' }}</td>
                  <td>{{ item.sortOrder ?? '—' }}</td>
                  <td>
                    <BaseStatusTag
                      :text="item.status === '1' ? '启用' : '停用'"
                      :tone="item.status === '1' ? 'green' : 'orange'"
                    />
                  </td>
                  <td class="cfg-nowrap">
                    <Button v-if="canEdit" size="small" type="link" @click="openEdit(item)">
                      编辑
                    </Button>
                    <Button v-if="canStatus" size="small" type="link" @click="confirmToggleStatus(item)">
                      {{ item.status === '1' ? '停用' : '启用' }}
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
            :description="tools.length > 0 ? '没有符合筛选条件的训练工具' : '暂无训练工具配置'"
          />
        </div>
      </Spin>
    </div>

    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="isEdit ? '保存修改' : '确认新增'"
      :title="isEdit ? '编辑训练工具' : '新增训练工具'"
      width="720px"
      @ok="submitForm"
    >
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem label="工具编码" required>
            <Select
              v-model:value="form.toolCode"
              :options="TOOL_CODE_OPTIONS"
              placeholder="选择或输入工具编码"
              show-search
            />
          </FormItem>
          <FormItem label="工具名称" required>
            <Input
              v-model:value="form.toolName"
              :maxlength="50"
              placeholder="如 找一找·目标搜寻"
            />
          </FormItem>
          <FormItem label="所属科目" required>
            <Select
              v-model:value="form.subjectCode"
              :options="subjectOptions"
              option-filter-prop="label"
              placeholder="请选择科目"
              show-search
            />
          </FormItem>
          <FormItem label="排序">
            <InputNumber v-model:value="form.sortOrder" class="w-full" :min="0" :max="9999" />
          </FormItem>
        </div>
        <FormItem label="玩法指引">
          <Textarea
            v-model:value="form.playGuide"
            :maxlength="500"
            :rows="2"
            placeholder="说明儿童如何操作与完成该训练工具"
            show-count
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-3" label="教师提示">
            <Input
              v-model:value="form.trainHint"
              :maxlength="200"
              placeholder="教师执行训练时的要点提示，可选"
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
.cfg-page { display: flex; flex-direction: column; gap: var(--base-space-5); }
.cfg-hero { display: flex; flex-wrap: wrap; gap: var(--base-space-4); align-items: center; justify-content: space-between; padding: var(--base-space-5); background: var(--base-primary-50); border: 1px solid var(--base-primary-100); border-radius: var(--base-radius-xl); }
.cfg-hero__main { display: flex; flex-direction: column; gap: var(--base-space-2); }
.cfg-hero__title { font-size: 20px; font-weight: 600; color: var(--base-ink); }
.cfg-hero__desc { font-size: 13px; color: var(--base-muted); }
.cfg-hero__stats { display: flex; flex-wrap: wrap; gap: var(--base-space-2); align-items: center; }
.cfg-hero__side { display: flex; gap: var(--base-space-3); align-items: center; }
.cfg-toolbar { display: flex; flex-wrap: wrap; gap: var(--base-space-3); align-items: center; justify-content: space-between; }
.cfg-toolbar__filters { display: flex; flex-wrap: wrap; gap: var(--base-space-3); align-items: center; }
.cfg-search { width: 240px; }
.cfg-filter-sm { width: 126px; }
.cfg-filter-md { width: 200px; }
.cfg-card { padding: var(--base-space-2); background: hsl(var(--card)); border: 1px solid var(--base-line); border-radius: var(--base-radius-lg); box-shadow: var(--base-shadow-sm); }
.cfg-table-wrap { overflow-x: auto; }
.cfg-table { width: 100%; font-size: 13px; border-collapse: collapse; }
.cfg-table th { padding: 8px 10px; font-weight: 600; color: var(--base-muted); text-align: left; white-space: nowrap; background: var(--base-neutral-50); border-bottom: 1px solid var(--base-line); }
.cfg-table td { padding: 8px 10px; vertical-align: top; color: var(--base-ink); border-bottom: 1px solid var(--base-line); }
.cfg-code { display: inline-block; width: fit-content; white-space: nowrap; padding: 2px 8px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 12px; font-weight: 600; color: var(--base-primary-700); background: var(--base-primary-50); border-radius: var(--base-radius-sm); }
.cfg-nowrap { white-space: nowrap; }
.cfg-wrap { line-height: 1.5; overflow-wrap: anywhere; }
.cfg-desc { min-width: 220px; line-height: 1.5; }
.cfg-desc-sm { min-width: 160px; font-size: 12px; color: var(--base-muted); }
.cfg-muted { font-size: 12px; color: var(--base-muted); }
.cfg-mt-1 { margin-top: 2px; }
.cfg-empty { padding: 40px 0; background: hsl(var(--card)); border: 1px dashed var(--base-line); border-radius: var(--base-radius-lg); }
</style>
