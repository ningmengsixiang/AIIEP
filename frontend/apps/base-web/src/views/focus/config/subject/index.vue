<script lang="ts" setup>
import type { FocusDimension, FocusSubject } from '#/api/focus/config';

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
  addFocusSubjectApi,
  changeFocusSubjectStatusApi,
  getFocusDimensionListApi,
  getFocusSubjectListApi,
  updateFocusSubjectApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigSubject' });

interface SubjectFormState {
  ageRange: string;
  category: string;
  description: string;
  dimensionCodes: string[];
  id?: number | string;
  sortOrder: number;
  status: string;
  subjectCode: string;
  subjectName: string;
}

const STATUS_OPTIONS = [
  { label: '启用', value: '1' },
  { label: '停用', value: '0' },
];
const CATEGORY_OPTIONS = ['注意', '记忆', '感知', '执行', '社交', '放松'].map(
  (item) => ({ label: item, value: item }),
);
const CATEGORY_TONE: Record<string, 'blue' | 'green' | 'orange' | 'purple' | 'rose'> = {
  注意: 'blue',
  记忆: 'purple',
  感知: 'green',
  执行: 'orange',
  社交: 'rose',
  放松: 'green',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:subject:add'));
const canEdit = computed(() => hasPerm('focus:config:subject:edit'));
const canStatus = computed(() => hasPerm('focus:config:subject:status'));

const loading = ref(false);
const errorMsg = ref('');
const subjects = ref<FocusSubject[]>([]);
const dimensions = ref<FocusDimension[]>([]);
const keyword = ref('');
const categoryFilter = ref<string | undefined>(undefined);
const statusFilter = ref<string | undefined>(undefined);

const dimensionOptions = computed(() =>
  dimensions.value
    .filter((d) => d.status === '0')
    .map((dim) => ({
      label: `${dim.dimensionCode} · ${dim.dimensionName}`,
      value: dim.dimensionCode,
    })),
);
const filteredSubjects = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return subjects.value.filter((item) => {
    if (categoryFilter.value && item.category !== categoryFilter.value) return false;
    if (statusFilter.value && item.status !== statusFilter.value) return false;
    if (!kw) return true;
    return (
      item.subjectCode.toLowerCase().includes(kw) ||
      item.subjectName.toLowerCase().includes(kw) ||
      (item.dimensionCodes ?? '').toLowerCase().includes(kw) ||
      (item.description ?? '').toLowerCase().includes(kw)
    );
  });
});
const activeCount = computed(
  () => subjects.value.filter((item) => item.status === '1').length,
);
const coveredCategories = computed(
  () => new Set(subjects.value.map((item) => item.category)).size,
);

async function loadData() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const [subjectList, dimList] = await Promise.all([
      getFocusSubjectListApi(),
      getFocusDimensionListApi().catch(() => [] as FocusDimension[]),
    ]);
    subjects.value = subjectList;
    dimensions.value = dimList;
  } catch {
    errorMsg.value = '训练科目库加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

const modalOpen = ref(false);
const submitting = ref(false);
const form = reactive<SubjectFormState>({
  ageRange: '4-9',
  category: '注意',
  description: '',
  dimensionCodes: [],
  sortOrder: 0,
  status: '1',
  subjectCode: '',
  subjectName: '',
});
const isEdit = computed(() => Boolean(form.id));

function nextSortOrder() {
  return subjects.value.reduce((max, item) => Math.max(max, item.sortOrder ?? 0), 0) + 1;
}

function openAdd() {
  if (!canAdd.value) return;
  form.id = undefined;
  form.subjectCode = '';
  form.subjectName = '';
  form.category = '注意';
  form.dimensionCodes = [];
  form.ageRange = '4-9';
  form.description = '';
  form.sortOrder = nextSortOrder();
  form.status = '1';
  modalOpen.value = true;
}

function openEdit(item: FocusSubject) {
  if (!canEdit.value) return;
  form.id = item.id;
  form.subjectCode = item.subjectCode;
  form.subjectName = item.subjectName;
  form.category = item.category;
  form.dimensionCodes = (item.dimensionCodes ?? '')
    .split(',')
    .map((code) => code.trim())
    .filter(Boolean);
  form.ageRange = item.ageRange ?? '';
  form.description = item.description ?? '';
  form.sortOrder = item.sortOrder ?? 0;
  form.status = item.status || '1';
  modalOpen.value = true;
}

function validateForm() {
  const code = form.subjectCode.trim();
  if (!code) return '请填写科目编码';
  if (!/^[A-Za-z0-9_-]+$/.test(code) || code.length > 30) {
    return '科目编码仅支持字母、数字、下划线与中划线，长度不超过 30';
  }
  if (!form.subjectName.trim()) return '请填写科目名称';
  if (form.subjectName.trim().length > 50) return '科目名称不超过 50 个字符';
  if (!form.category) return '请选择能力分类';
  if ((form.description ?? '').length > 500) return '科目说明不超过 500 个字符';
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const payload = {
    ageRange: form.ageRange.trim() || undefined,
    category: form.category,
    description: form.description.trim() || undefined,
    dimensionCodes: form.dimensionCodes.join(',') || undefined,
    id: form.id,
    sortOrder: form.sortOrder,
    status: form.status,
    subjectCode: form.subjectCode.trim(),
    subjectName: form.subjectName.trim(),
  };
  submitting.value = true;
  try {
    if (form.id) {
      await updateFocusSubjectApi(payload);
      message.success('科目已修改');
    } else {
      await addFocusSubjectApi(payload);
      message.success('科目已新增');
    }
    modalOpen.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

function confirmToggleStatus(item: FocusSubject) {
  if (!canStatus.value) return;
  const next = item.status === '1' ? '0' : '1';
  const actionText = next === '1' ? '启用' : '停用';
  Modal.confirm({
    content:
      next === '0'
        ? `停用后该科目不在训练科目库中作为可用科目展示，已关联的历史训练与关卡不受影响。确定停用「${item.subjectName}」吗？`
        : `启用后该科目可在训练科目库中正常使用。确定启用「${item.subjectName}」吗？`,
    okText: `确认${actionText}`,
    title: `${actionText}科目`,
    async onOk() {
      await changeFocusSubjectStatusApi(item.id, next);
      message.success(`科目已${actionText}`);
      await loadData();
    },
  });
}

function resetFilters() {
  keyword.value = '';
  categoryFilter.value = undefined;
  statusFilter.value = undefined;
}

onMounted(loadData);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">训练科目库</div>
          <div class="cfg-hero__desc">
            沉淀儿童端可训练的能力科目，按注意、记忆、感知、执行、社交与放松分类，并与评估维度、训练工具关联。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${subjects.length} 个科目`" tone="blue" />
            <BaseStatusTag :text="`${activeCount} 个启用`" tone="green" />
            <BaseStatusTag :text="`覆盖 ${coveredCategories} 类能力`" tone="purple" />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadData">刷新</Button>
        </div>
      </div>

      <Alert
        message="科目编码由字母、数字、下划线或中划线组成，租户内唯一；每个科目可关联一个或多个评估维度，供训练工具库引用。"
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
            placeholder="搜索科目编码 / 名称 / 说明"
          />
          <Select
            v-model:value="categoryFilter"
            allow-clear
            class="cfg-filter-sm"
            :options="CATEGORY_OPTIONS"
            placeholder="全部能力"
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
        <Button v-if="canAdd" type="primary" @click="openAdd">新增科目</Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredSubjects.length > 0" class="cfg-card">
          <div class="cfg-table-wrap">
            <table class="cfg-table">
              <colgroup>
                <col style="width: 150px" />
                <col style="width: 160px" />
                <col style="width: 82px" />
                <col style="width: 170px" />
                <col style="width: 80px" />
                <col />
                <col style="width: 70px" />
                <col style="width: 64px" />
                <col style="width: 110px" />
              </colgroup>
              <thead>
                <tr>
                  <th>科目编码</th>
                  <th>科目名称</th>
                  <th>能力分类</th>
                  <th>关联维度</th>
                  <th>适用年龄</th>
                  <th>科目说明</th>
                  <th>状态</th>
                  <th>排序</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in filteredSubjects" :key="item.id">
                  <td><span class="cfg-code">{{ item.subjectCode }}</span></td>
                  <td class="cfg-nowrap">{{ item.subjectName }}</td>
                  <td>
                    <BaseStatusTag
                      :text="item.category"
                      :tone="CATEGORY_TONE[item.category] ?? 'blue'"
                    />
                  </td>
                  <td class="cfg-wrap">{{ item.dimensionCodes || '—' }}</td>
                  <td class="cfg-nowrap">{{ item.ageRange ? `${item.ageRange} 岁` : '—' }}</td>
                  <td class="cfg-desc">{{ item.description || '—' }}</td>
                  <td>
                    <BaseStatusTag
                      :text="item.status === '1' ? '启用' : '停用'"
                      :tone="item.status === '1' ? 'green' : 'orange'"
                    />
                  </td>
                  <td>{{ item.sortOrder ?? '—' }}</td>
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
            :description="subjects.length > 0 ? '没有符合筛选条件的科目' : '暂无科目配置'"
          />
        </div>
      </Spin>
    </div>

    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="isEdit ? '保存修改' : '确认新增'"
      :title="isEdit ? '编辑训练科目' : '新增训练科目'"
      width="720px"
      @ok="submitForm"
    >
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem label="科目编码" required>
            <Input
              v-model:value="form.subjectCode"
              :maxlength="30"
              placeholder="如 ATT-FIND"
            />
          </FormItem>
          <FormItem label="科目名称" required>
            <Input
              v-model:value="form.subjectName"
              :maxlength="50"
              placeholder="如 视觉搜寻"
            />
          </FormItem>
          <FormItem label="能力分类" required>
            <Select v-model:value="form.category" :options="CATEGORY_OPTIONS" />
          </FormItem>
          <FormItem label="适用年龄">
            <Input v-model:value="form.ageRange" :maxlength="20" placeholder="如 4-9" />
          </FormItem>
        </div>
        <FormItem label="关联评估维度">
          <Select
            v-model:value="form.dimensionCodes"
            mode="multiple"
            :options="dimensionOptions"
            option-filter-prop="label"
            placeholder="选择 1 个或多个维度"
            show-search
          />
        </FormItem>
        <FormItem label="科目说明">
          <Textarea
            v-model:value="form.description"
            :maxlength="500"
            :rows="2"
            placeholder="说明本科目训练的核心能力与适用场景"
            show-count
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem label="排序">
            <InputNumber v-model:value="form.sortOrder" class="w-full" :min="0" :max="9999" />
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
.cfg-card { padding: var(--base-space-2); background: hsl(var(--card)); border: 1px solid var(--base-line); border-radius: var(--base-radius-lg); box-shadow: var(--base-shadow-sm); }
.cfg-table-wrap { overflow-x: auto; }
.cfg-table { width: 100%; font-size: 13px; border-collapse: collapse; }
.cfg-table th { padding: 8px 10px; font-weight: 600; color: var(--base-muted); text-align: left; white-space: nowrap; background: var(--base-neutral-50); border-bottom: 1px solid var(--base-line); }
.cfg-table td { padding: 8px 10px; vertical-align: top; color: var(--base-ink); border-bottom: 1px solid var(--base-line); }
.cfg-code { display: inline-block; width: fit-content; white-space: nowrap; padding: 2px 8px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 12px; font-weight: 600; color: var(--base-primary-700); background: var(--base-primary-50); border-radius: var(--base-radius-sm); }
.cfg-nowrap { white-space: nowrap; }
.cfg-wrap { line-height: 1.5; overflow-wrap: anywhere; }
.cfg-desc { min-width: 200px; line-height: 1.5; }
.cfg-empty { padding: 40px 0; background: hsl(var(--card)); border: 1px dashed var(--base-line); border-radius: var(--base-radius-lg); }
</style>
