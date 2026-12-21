<script lang="ts" setup>
import type { FocusTemplate, FocusTemplateForm } from '#/api/focus/config';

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
  message,
  Modal,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  addFocusTemplateApi,
  getFocusTemplateListApi,
  updateFocusTemplateApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigTemplate' });

interface SectionForm {
  description: string;
  fields: string[];
  key: string;
  title: string;
}

interface TemplateFormState {
  id?: number | string;
  isEdit: boolean;
  status: string;
  tplName: string;
  tplType: string;
  version: string;
}

const TPL_TYPE_OPTIONS = [
  { label: 'IEP 个别化教育计划', value: '1' },
  { label: '阶段报告', value: '2' },
  { label: '评估表', value: '3' },
  { label: '知情同意书', value: '4' },
  { label: '家长版报告', value: '5' },
];
const TPL_TYPE_NAMES: Record<string, string> = {
  '1': 'IEP',
  '2': '报告',
  '3': '评估表',
  '4': '同意书',
  '5': '家长版报告',
};
const STATUS_OPTIONS = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' },
];
/** 各模板类型系统强制字段基线（与后端 BASE_LOCKED_FIELDS 对齐） */
const BASE_LOCKED_FIELDS: Record<string, string[]> = {
  '1': [
    'plan_no',
    'child_name',
    'plan_type',
    'start_date',
    'end_date',
    'team_members',
    'goals',
    'services',
    'review_cycle',
  ],
  '2': [
    'report_no',
    'child_name',
    'period',
    'assess_summary',
    'goal_progress',
    'training_summary',
    'next_suggest',
    'disclaimer',
  ],
  '3': [
    'assessment_no',
    'child_name',
    'assess_type',
    'dimension_scores',
    'observations',
    'disclaimer',
  ],
  '4': [
    'consent_no',
    'child_name',
    'scope',
    'expire_date',
    'signer',
    'disclaimer',
  ],
  '5': ['child_name', 'period', 'summary', 'home_suggest', 'disclaimer'],
};
const FIELD_LABELS: Record<string, string> = {
  plan_no: '计划编号',
  child_name: '儿童姓名',
  plan_type: '计划类型',
  start_date: '开始日期',
  end_date: '结束日期',
  team_members: '团队成员',
  goals: '目标列表',
  services: '服务安排',
  review_cycle: '复核周期',
  report_no: '报告编号',
  period: '周期',
  assess_summary: '评估摘要',
  goal_progress: '目标进展',
  training_summary: '训练摘要',
  next_suggest: '下一步建议',
  disclaimer: '合规声明',
  assessment_no: '评估编号',
  assess_type: '评估类型',
  dimension_scores: '维度得分',
  observations: '观察记录',
  consent_no: '同意书编号',
  scope: '授权范围',
  expire_date: '到期日期',
  signer: '签署人',
  summary: '阶段摘要',
  home_suggest: '家庭建议',
};
const KEY_PATTERN = /^[A-Za-z0-9_-]+$/;

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:template:add'));
const canEdit = computed(() => hasPerm('focus:config:template:edit'));

const loading = ref(false);
const errorMsg = ref('');
const templates = ref<FocusTemplate[]>([]);
const keyword = ref('');
const typeFilter = ref<string | undefined>(undefined);
const statusFilter = ref<string | undefined>(undefined);

const filteredTemplates = computed<FocusTemplate[]>(() => {
  const kw = keyword.value.trim().toLowerCase();
  return templates.value.filter((tpl) => {
    if (typeFilter.value && tpl.tplType !== typeFilter.value) {
      return false;
    }
    if (statusFilter.value && tpl.status !== statusFilter.value) {
      return false;
    }
    if (!kw) {
      return true;
    }
    const typeName = tpl.tplTypeName ?? TPL_TYPE_NAMES[tpl.tplType] ?? '';
    return (
      tpl.tplName.toLowerCase().includes(kw) ||
      tpl.version.toLowerCase().includes(kw) ||
      typeName.toLowerCase().includes(kw) ||
      (tpl.lockedFields ?? '').toLowerCase().includes(kw)
    );
  });
});
const activeCount = computed(
  () => templates.value.filter((t) => t.status === '0').length,
);
const coveredTypeCount = computed(
  () => new Set(templates.value.map((t) => t.tplType)).size,
);

async function loadTemplates() {
  loading.value = true;
  errorMsg.value = '';
  try {
    templates.value = await getFocusTemplateListApi();
  } catch {
    errorMsg.value = '模板配置加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

function fieldLabel(field: string) {
  const label = FIELD_LABELS[field];
  return label ? `${label}（${field}）` : field;
}

function splitLocked(raw?: string) {
  if (!raw) {
    return [];
  }
  const seen = new Set<string>();
  for (const part of raw.split(/[,，]/)) {
    const trimmed = part.trim();
    if (trimmed) {
      seen.add(trimmed);
    }
  }
  return [...seen];
}

function templateLocked(tpl: FocusTemplate) {
  if (tpl.lockedFieldList && tpl.lockedFieldList.length > 0) {
    return [...tpl.lockedFieldList];
  }
  const parsed = splitLocked(tpl.lockedFields);
  return parsed.length > 0
    ? parsed
    : [...(BASE_LOCKED_FIELDS[tpl.tplType] ?? [])];
}

function defaultSections(tplType: string, locked: string[]): SectionForm[] {
  const typeName = TPL_TYPE_NAMES[tplType] ?? '模板';
  const mainFields = locked.filter((f) => f !== 'disclaimer');
  const sections: SectionForm[] = [];
  if (mainFields.length > 0) {
    sections.push({
      description: '可调整本节说明文字与字段分布；系统强制字段不可删除。',
      fields: mainFields,
      key: 'basic',
      title: `${typeName}正文`,
    });
  }
  if (locked.includes('disclaimer')) {
    sections.push({
      description: '合规声明由系统生成，不可删除。',
      fields: ['disclaimer'],
      key: 'disclaimer',
      title: '合规声明',
    });
  }
  if (sections.length === 0) {
    sections.push({
      description: '',
      fields: [...locked],
      key: 'basic',
      title: `${typeName}正文`,
    });
  }
  return sections;
}

function parseSections(tpl: FocusTemplate, locked: string[]): SectionForm[] {
  if (tpl.contentJson) {
    try {
      const parsed = JSON.parse(tpl.contentJson) as {
        sections?: unknown;
      };
      if (Array.isArray(parsed.sections) && parsed.sections.length > 0) {
        const list: SectionForm[] = [];
        for (const raw of parsed.sections) {
          if (!raw || typeof raw !== 'object') {
            continue;
          }
          const obj = raw as Record<string, unknown>;
          list.push({
            description:
              typeof obj.description === 'string' ? obj.description : '',
            fields: Array.isArray(obj.fields)
              ? obj.fields
                  .filter((f): f is string => typeof f === 'string')
                  .map((f) => f.trim())
                  .filter(Boolean)
              : [],
            key: typeof obj.key === 'string' ? obj.key : '',
            title: typeof obj.title === 'string' ? obj.title : '',
          });
        }
        if (list.length > 0) {
          return list;
        }
      }
    } catch {
      // 遗留内容无法解析时回退到按强制字段生成的默认章节
    }
  }
  return defaultSections(tpl.tplType, locked);
}

/* ===== 新增 / 编辑 ===== */
const modalOpen = ref(false);
const submitting = ref(false);
const form = reactive<TemplateFormState>({
  isEdit: false,
  status: '0',
  tplName: '',
  tplType: '1',
  version: '1.0',
});
const lockedFields = ref<string[]>([]);
const sections = ref<SectionForm[]>([]);

const allFieldOptions = computed(() => {
  const set = new Set<string>(lockedFields.value);
  for (const section of sections.value) {
    for (const field of section.fields) {
      set.add(field);
    }
  }
  return [...set].map((field) => ({
    label: fieldLabel(field),
    value: field,
  }));
});
const coveredCount = computed(() => {
  const covered = new Set<string>();
  for (const section of sections.value) {
    for (const field of section.fields) {
      covered.add(field);
    }
  }
  return lockedFields.value.filter((field) => covered.has(field)).length;
});
const missingFields = computed(() => {
  const covered = new Set<string>();
  for (const section of sections.value) {
    for (const field of section.fields) {
      covered.add(field);
    }
  }
  return lockedFields.value.filter((field) => !covered.has(field));
});

function openAdd() {
  if (!canAdd.value) {
    return;
  }
  form.isEdit = false;
  form.id = undefined;
  form.tplType = '1';
  form.tplName = '';
  form.version = '1.0';
  form.status = '0';
  lockedFields.value = [...(BASE_LOCKED_FIELDS['1'] ?? [])];
  sections.value = defaultSections('1', lockedFields.value);
  modalOpen.value = true;
}

function handleTypeChange(value: unknown) {
  if (form.isEdit) {
    return;
  }
  const type = String(value ?? '1');
  form.tplType = type;
  lockedFields.value = [...(BASE_LOCKED_FIELDS[type] ?? [])];
  sections.value = defaultSections(type, lockedFields.value);
}

function openEdit(tpl: FocusTemplate) {
  if (!canEdit.value) {
    return;
  }
  form.isEdit = true;
  form.id = tpl.id;
  form.tplType = tpl.tplType;
  form.tplName = tpl.tplName;
  form.version = tpl.version;
  form.status = tpl.status || '0';
  lockedFields.value = templateLocked(tpl);
  sections.value = parseSections(tpl, lockedFields.value);
  modalOpen.value = true;
}

function addSection() {
  if (sections.value.length >= 30) {
    message.warning('模板章节不能超过 30 个');
    return;
  }
  let idx = sections.value.length + 1;
  let key = `section_${idx}`;
  while (sections.value.some((s) => s.key === key)) {
    idx += 1;
    key = `section_${idx}`;
  }
  sections.value.push({
    description: '',
    fields: [],
    key,
    title: `新章节 ${idx}`,
  });
}

function removeSection(index: number) {
  if (sections.value.length <= 1) {
    message.warning('模板至少保留 1 个章节');
    return;
  }
  sections.value.splice(index, 1);
}

function moveSection(index: number, delta: number) {
  const target = index + delta;
  if (target < 0 || target >= sections.value.length) {
    return;
  }
  const list = [...sections.value];
  const [item] = list.splice(index, 1);
  if (item) {
    list.splice(target, 0, item);
    sections.value = list;
  }
}

function validateForm(): string | undefined {
  if (!form.tplName.trim()) {
    return '请填写模板名称';
  }
  if (!form.version.trim()) {
    return '请填写版本号';
  }
  if (!/^[A-Za-z0-9._-]+$/.test(form.version.trim())) {
    return '版本号仅支持字母、数字、点、连字符与下划线';
  }
  if (sections.value.length === 0) {
    return '模板至少保留 1 个章节';
  }
  if (sections.value.length > 30) {
    return '模板章节不能超过 30 个';
  }
  const keys = new Set<string>();
  for (const [i, section] of sections.value.entries()) {
    const key = section.key.trim();
    const title = section.title.trim();
    if (!key) {
      return `第 ${i + 1} 个章节缺少章节键（key）`;
    }
    if (!KEY_PATTERN.test(key) || key.length > 30) {
      return `章节「${key}」键不合法（字母/数字/-/_，最多 30 字）`;
    }
    if (keys.has(key)) {
      return `章节键重复：${key}`;
    }
    keys.add(key);
    if (!title) {
      return `章节「${key}」标题不能为空`;
    }
    if (title.length > 100) {
      return `章节「${key}」标题不能超过 100 字`;
    }
    if (section.description.length > 500) {
      return `章节「${key}」说明文字不能超过 500 字`;
    }
  }
  if (missingFields.value.length > 0) {
    return `强制字段不可删除：请先分配 ${missingFields.value.join('、')}`;
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const cleanSections = sections.value.map((section) => {
    const fields = [
      ...new Set(section.fields.map((f) => f.trim()).filter(Boolean)),
    ];
    const item: Record<string, unknown> = {
      fields,
      key: section.key.trim(),
      title: section.title.trim(),
    };
    const desc = section.description.trim();
    if (desc) {
      item.description = desc;
    }
    return item;
  });
  const payload: FocusTemplateForm = {
    contentJson: JSON.stringify({ engine: 'html', sections: cleanSections }),
    lockedFields: lockedFields.value.join(','),
    status: form.status,
    tplName: form.tplName.trim(),
    tplType: form.tplType,
    version: form.version.trim(),
  };
  if (form.isEdit && form.id) {
    payload.id = form.id;
  }
  submitting.value = true;
  try {
    if (form.isEdit) {
      await updateFocusTemplateApi(payload);
      message.success('模板已修改');
    } else {
      await addFocusTemplateApi(payload);
      message.success('模板已新增');
    }
    modalOpen.value = false;
    await loadTemplates();
  } finally {
    submitting.value = false;
  }
}

function resetFilters() {
  keyword.value = '';
  typeFilter.value = undefined;
  statusFilter.value = undefined;
}

onMounted(loadTemplates);
</script>

<template>
  <BasePage>
    <div class="cfg-page">
      <div class="cfg-hero">
        <div class="cfg-hero__main">
          <div class="cfg-hero__title">模板配置</div>
          <div class="cfg-hero__desc">
            维护 IEP、阶段报告、评估表、知情同意书与家长版报告模板（F4.12 /
            F12.3）；可调整章节顺序与说明文字，强制字段不可删除或修改；同类型同版本唯一。
          </div>
          <div class="cfg-hero__stats">
            <BaseStatusTag :text="`${templates.length} 个模板`" tone="blue" />
            <BaseStatusTag :text="`${activeCount} 个启用`" tone="green" />
            <BaseStatusTag
              :text="`覆盖 ${coveredTypeCount} / 5 类`"
              tone="purple"
            />
          </div>
        </div>
        <div class="cfg-hero__side">
          <Button :loading="loading" @click="loadTemplates">刷新</Button>
        </div>
      </div>

      <Alert
        message="强制字段保护：评估引用、量化目标、签字、合规声明等系统锁定字段不可删除或修改；章节可增删、调序与修改说明文字，但每个强制字段必须至少出现在一个章节中。模板类型与版本创建后不可修改，同类型至少保留一个启用版本。"
        show-icon
        type="warning"
      />

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadTemplates">重试</Button>
        </template>
      </Alert>

      <div class="cfg-toolbar">
        <div class="cfg-toolbar__filters">
          <Input
            v-model:value="keyword"
            allow-clear
            class="cfg-search"
            placeholder="搜索模板名称 / 版本 / 类型 / 锁定字段"
          />
          <Select
            v-model:value="typeFilter"
            allow-clear
            class="cfg-filter"
            :options="TPL_TYPE_OPTIONS"
            placeholder="全部模板类型"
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
          新增模板
        </Button>
      </div>

      <Spin :spinning="loading">
        <div v-if="filteredTemplates.length > 0" class="cfg-card">
          <div class="cfg-table-wrap">
            <table class="cfg-table">
              <thead>
                <tr>
                  <th>模板类型</th>
                  <th>模板名称</th>
                  <th>版本</th>
                  <th>章节数</th>
                  <th>强制字段（locked_fields）</th>
                  <th>状态</th>
                  <th>更新时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="tpl in filteredTemplates" :key="tpl.id">
                  <td class="cfg-nowrap">
                    <BaseStatusTag
                      :text="
                        tpl.tplTypeName ||
                        TPL_TYPE_NAMES[tpl.tplType] ||
                        tpl.tplType
                      "
                      tone="blue"
                    />
                  </td>
                  <td class="cfg-name">{{ tpl.tplName }}</td>
                  <td class="cfg-nowrap">
                    <span class="cfg-code">v{{ tpl.version }}</span>
                  </td>
                  <td>{{ tpl.sectionCount ?? 0 }}</td>
                  <td>
                    <div class="cfg-tags">
                      <span
                        v-for="field in templateLocked(tpl)"
                        :key="field"
                        class="cfg-lock-tag"
                        :title="field"
                      >
                        {{ FIELD_LABELS[field] || field }}
                      </span>
                      <span
                        v-if="templateLocked(tpl).length === 0"
                        class="cfg-muted"
                      >
                        —
                      </span>
                    </div>
                  </td>
                  <td class="cfg-nowrap">
                    <BaseStatusTag
                      :text="tpl.status === '1' ? '停用' : '正常'"
                      :tone="tpl.status === '1' ? 'orange' : 'green'"
                    />
                  </td>
                  <td class="cfg-nowrap cfg-muted">
                    {{ tpl.updateTime || tpl.createTime || '—' }}
                  </td>
                  <td>
                    <Button
                      v-if="canEdit"
                      size="small"
                      type="link"
                      @click="openEdit(tpl)"
                    >
                      编辑
                    </Button>
                    <span v-else>—</span>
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
              templates.length > 0 ? '没有符合筛选条件的模板' : '暂无模板配置'
            "
          />
        </div>
      </Spin>
    </div>

    <!-- 模板新增 / 编辑 -->
    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="form.isEdit ? '保存修改' : '确认新增'"
      :title="form.isEdit ? '编辑模板' : '新增模板'"
      width="920px"
      @ok="submitForm"
    >
      <Alert
        class="mb-3"
        :message="
          form.isEdit
            ? '模板类型、版本与强制字段创建后不可修改；章节可增删、调序与修改说明文字，但全部强制字段必须保留在章节中；同类型至少保留一个启用版本。'
            : '新增模板锁定字段默认使用该类型系统强制字段基线；同类型同版本只能存在一个模板；章节须覆盖全部强制字段。'
        "
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="模板类型" required>
            <Select
              v-model:value="form.tplType"
              :disabled="form.isEdit"
              :options="TPL_TYPE_OPTIONS"
              @change="handleTypeChange"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="版本" required>
            <Input
              v-model:value="form.version"
              :disabled="form.isEdit"
              :maxlength="20"
              placeholder="如 1.0（字母/数字/./-/_）"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="模板名称" required>
            <Input
              v-model:value="form.tplName"
              :maxlength="100"
              placeholder="如 IEP 个别化教育计划模板 v1.0"
            />
          </FormItem>
          <FormItem label="状态">
            <Select v-model:value="form.status" :options="STATUS_OPTIONS" />
          </FormItem>
        </div>

        <FormItem label="系统强制字段（只读锁定，不可删除或修改）">
          <div class="cfg-tags cfg-locked-box">
            <span
              v-for="field in lockedFields"
              :key="field"
              class="cfg-lock-tag cfg-lock-tag--strong"
              :title="field"
            >
              {{ FIELD_LABELS[field] || field }}（{{ field }}）
            </span>
          </div>
          <div class="cfg-hint">
            已分配 {{ coveredCount }} / {{ lockedFields.length }} 个强制字段
            <span v-if="missingFields.length > 0" class="cfg-hint--warn">
              · 尚未分配：{{ missingFields.join('、') }}
            </span>
          </div>
        </FormItem>

        <div class="cfg-sections-head">
          <div class="cfg-sections-title">
            章节目录与说明文字（共 {{ sections.length }} / 30 节）
          </div>
          <Button size="small" type="dashed" @click="addSection">
            新增章节
          </Button>
        </div>
        <Alert
          v-if="missingFields.length > 0"
          class="mb-3"
          :message="`强制字段不可删除：以下字段尚未出现在任何章节中——${missingFields.join('、')}`"
          show-icon
          type="error"
        />

        <div class="cfg-sections">
          <section
            v-for="(section, index) in sections"
            :key="`${index}-${section.key}`"
            class="cfg-section"
          >
            <header class="cfg-section__head">
              <span class="cfg-section__index">第 {{ index + 1 }} 节</span>
              <div class="cfg-section__ops">
                <Button
                  :disabled="index === 0"
                  size="small"
                  @click="moveSection(index, -1)"
                >
                  上移
                </Button>
                <Button
                  :disabled="index === sections.length - 1"
                  size="small"
                  @click="moveSection(index, 1)"
                >
                  下移
                </Button>
                <Button
                  :disabled="sections.length <= 1"
                  danger
                  size="small"
                  @click="removeSection(index)"
                >
                  删除章节
                </Button>
              </div>
            </header>
            <div class="base-form-grid-4">
              <FormItem label="章节键（key）" required>
                <Input
                  v-model:value="section.key"
                  :maxlength="30"
                  placeholder="字母/数字/-/_，如 basic"
                />
              </FormItem>
              <FormItem class="base-col-span-3" label="章节标题" required>
                <Input
                  v-model:value="section.title"
                  :maxlength="100"
                  placeholder="如 基本信息与计划要素"
                />
              </FormItem>
            </div>
            <FormItem label="章节说明文字（可调整）">
              <Textarea
                v-model:value="section.description"
                :maxlength="500"
                placeholder="可选，最多 500 字"
                :rows="2"
                show-count
              />
            </FormItem>
            <FormItem label="本节包含字段（强制字段须至少分配到一个章节）">
              <Select
                v-model:value="section.fields"
                :options="allFieldOptions"
                mode="multiple"
                option-filter-prop="label"
                placeholder="选择本节包含的字段"
                show-search
              />
            </FormItem>
          </section>
        </div>
        <div v-if="sections.length === 0" class="cfg-empty cfg-empty--inner">
          <Empty
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="暂无章节，请点击「新增章节」"
          />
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
  width: 260px;
}

.cfg-filter {
  width: 210px;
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

.cfg-name {
  min-width: 190px;
  line-height: 1.5;
}

.cfg-nowrap {
  white-space: nowrap;
}

.cfg-muted {
  font-size: 12px;
  color: var(--base-muted);
}

.cfg-code {
  display: inline-block;
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.cfg-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.cfg-lock-tag {
  display: inline-block;
  max-width: 160px;
  padding: 1px 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 12px;
  color: var(--base-primary-700);
  white-space: nowrap;
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-sm);
}

.cfg-lock-tag--strong {
  max-width: none;
  padding: 2px 8px;
  font-weight: 500;
}

.cfg-locked-box {
  padding: var(--base-space-2) var(--base-space-3);
  background: var(--base-neutral-50);
  border: 1px dashed var(--base-line);
  border-radius: var(--base-radius-md);
}

.cfg-hint {
  margin-top: var(--base-space-2);
  font-size: 12px;
  color: var(--base-muted);
}

.cfg-hint--warn {
  font-weight: 600;
  color: var(--base-danger, #d4380d);
}

.cfg-sections-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: var(--base-space-2) 0;
}

.cfg-sections-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--base-ink);
}

.cfg-sections {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  max-height: 46vh;
  padding-right: var(--base-space-1);
  overflow-y: auto;
}

.cfg-section {
  padding: var(--base-space-3);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.cfg-section__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--base-space-2);
}

.cfg-section__index {
  font-size: 13px;
  font-weight: 600;
  color: var(--base-primary-700);
}

.cfg-section__ops {
  display: flex;
  gap: var(--base-space-2);
}

.cfg-empty {
  padding: var(--base-space-5);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.cfg-empty--inner {
  border-style: dashed;
}
</style>
