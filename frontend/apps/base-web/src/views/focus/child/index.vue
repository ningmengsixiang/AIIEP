<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusChild,
  FocusChildArchiveCheck,
  FocusChildDeptOption,
  FocusChildDuplicate,
  FocusChildExport,
  FocusChildForm,
  FocusChildUserOption,
} from '#/api/focus/child';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  DatePicker,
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
  addFocusChildApi,
  checkFocusChildDuplicateApi,
  exportFocusChildApi,
  focusChildActionApi,
  getFocusChildArchiveCheckApi,
  getFocusChildListApi,
  getFocusChildOptionsApi,
  updateFocusChildApi,
} from '#/api/focus/child';
import { dictLabel, getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusChildList' });

type ActionKind = 'archive' | 'close' | 'invalidate' | 'pause' | 'resume';

const CERT_TYPE_OPTIONS = [
  { label: '身份证', value: '1' },
  { label: '残疾证', value: '2' },
  { label: '诊断证明', value: '3' },
  { label: '其他', value: '4' },
];
const RESCUE_OPTIONS = [
  { label: '否', value: '0' },
  { label: '是', value: '1' },
  { label: '待申请', value: '2' },
];
const STATUS_TONE: Record<string, BaseTone> = {
  '0': 'red',
  '1': 'green',
  '2': 'orange',
  '3': 'blue',
  '4': 'purple',
};
const STATUS_FALLBACK: Record<string, string> = {
  '0': '作废',
  '1': '在训',
  '2': '暂停',
  '3': '结案',
  '4': '归档',
};
const CONSENT_TONE: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'green',
  '2': 'red',
  '3': 'brown',
};
const CONSENT_FALLBACK: Record<string, string> = {
  '0': '无',
  '1': '有效',
  '2': '已过期',
  '3': '已撤回',
};
const ACTION_META: Record<
  Exclude<ActionKind, 'resume'>,
  { danger?: boolean; needReason: boolean; okText: string; title: string }
> = {
  pause: { needReason: true, okText: '确认暂停', title: '暂停在训' },
  close: { needReason: true, okText: '确认结案', title: '结案' },
  archive: { needReason: false, okText: '确认归档', title: '归档' },
  invalidate: {
    danger: true,
    needReason: false,
    okText: '确认作废',
    title: '作废档案',
  },
};

const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:child:add'));
const canEdit = computed(() => hasPerm('focus:child:edit'));
const canExport = computed(() => hasPerm('focus:child:export'));

const refreshKey = ref(0);
const childStatusDict = ref<DictDataItem[]>([]);
const consentStatusDict = ref<DictDataItem[]>([]);
const genderDict = ref<DictDataItem[]>([]);
const disabilityDict = ref<DictDataItem[]>([]);
const deptOptions = ref<FocusChildDeptOption[]>([]);
const userOptions = ref<FocusChildUserOption[]>([]);

const statusSelectOptions = computed(() => toOptions(childStatusDict.value));
const consentSelectOptions = computed(() => toOptions(consentStatusDict.value));
const genderSelectOptions = computed(() => toOptions(genderDict.value));
const disabilitySelectOptions = computed(() => toOptions(disabilityDict.value));
const deptSelectOptions = computed(() =>
  deptOptions.value.map((d) => ({ label: d.deptName, value: d.deptId })),
);
const userSelectOptions = computed(() =>
  userOptions.value.map((u) => ({
    label: `${u.nickName || u.userName}（${u.userName}）`,
    value: u.userId,
  })),
);

function statusText(value?: string) {
  return (
    dictLabel(childStatusDict.value, value) ||
    STATUS_FALLBACK[value ?? ''] ||
    value ||
    '-'
  );
}
function consentText(value?: string) {
  return (
    dictLabel(consentStatusDict.value, value) ||
    CONSENT_FALLBACK[value ?? ''] ||
    value ||
    '-'
  );
}
function genderText(value?: string) {
  return dictLabel(genderDict.value, value) || value || '-';
}
function disabilityText(value?: string) {
  if (!value) return '-';
  return value
    .split(',')
    .filter(Boolean)
    .map((v) => dictLabel(disabilityDict.value, v))
    .join('、');
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入姓名' },
      fieldName: 'name',
      label: '姓名',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童编号' },
      fieldName: 'childNo',
      label: '儿童编号',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: statusSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: deptSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'deptId',
      label: '归属部门',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: consentSelectOptions.value,
        placeholder: '全部',
      },
      fieldName: 'consentStatus',
      label: '同意状态',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'childNo', title: '儿童编号', width: 120 },
    {
      field: 'name',
      slots: { default: 'name' },
      title: '姓名',
      width: 110,
    },
    {
      field: 'gender',
      slots: { default: 'gender' },
      title: '性别',
      width: 70,
    },
    { field: 'birthDate', title: '出生日期', width: 110 },
    { field: 'deptName', minWidth: 120, title: '归属部门' },
    { field: 'className', title: '班级', width: 100 },
    { field: 'primaryUserName', title: '主责教师/治疗师', width: 130 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    {
      field: 'consentStatus',
      slots: { default: 'consentStatus' },
      title: '同意状态',
      width: 100,
    },
    { field: 'guardianPhoneMask', title: '监护人手机号', width: 140 },
    { field: 'intakeDate', title: '入训日期', width: 110 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 320,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getFocusChildListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadDicts() {
  const [statusDict, consentDict, genderDictData, disabilityDictData] =
    await Promise.all([
      getDictsApi('focus_child_status').catch((): DictDataItem[] => []),
      getDictsApi('focus_consent_status').catch((): DictDataItem[] => []),
      getDictsApi('focus_gender').catch((): DictDataItem[] => []),
      getDictsApi('focus_disability_type').catch((): DictDataItem[] => []),
    ]);
  childStatusDict.value = statusDict;
  consentStatusDict.value = consentDict;
  genderDict.value = genderDictData;
  disabilityDict.value = disabilityDictData;
}

async function loadOptions() {
  try {
    const res = await getFocusChildOptionsApi();
    deptOptions.value = res.depts;
    userOptions.value = res.users;
  } catch {
    deptOptions.value = [];
    userOptions.value = [];
  }
}

function goDetail(row: FocusChild) {
  router.push({ path: '/focus/child/detail', query: { id: String(row.id) } });
}

/* ===== 新增 / 编辑 ===== */
interface ChildFormState {
  birthDate?: string;
  certNo: string;
  certType?: string;
  className: string;
  deptId?: number | string;
  disabilityTags: string[];
  gender?: string;
  guardianName: string;
  guardianPhone: string;
  guardianRelation: string;
  intakeDate?: string;
  name: string;
  primaryUserId?: number | string;
  remark: string;
  rescueEligible: string;
}

const editOpen = ref(false);
const editSaving = ref(false);
const editingId = ref<null | number | string>(null);
const editingRow = ref<FocusChild>();
const duplicateHits = ref<FocusChildDuplicate[]>([]);
const form = reactive<ChildFormState>({
  birthDate: undefined,
  certNo: '',
  certType: undefined,
  className: '',
  deptId: undefined,
  disabilityTags: [],
  gender: undefined,
  guardianName: '',
  guardianPhone: '',
  guardianRelation: '',
  intakeDate: undefined,
  name: '',
  primaryUserId: undefined,
  remark: '',
  rescueEligible: '0',
});

const duplicateText = computed(() => {
  if (duplicateHits.value.length === 0) return '';
  const items = duplicateHits.value
    .map(
      (d) =>
        `${d.childNo ?? '-'}（${statusText(d.status)}，${d.certNoMask ?? '无证件号'}）`,
    )
    .join('；');
  return `查重提示：已存在姓名、出生日期相同的档案 ${duplicateHits.value.length} 份 —— ${items}。不阻断建档，请确认后再提交。`;
});

async function runDuplicateCheck() {
  if (editingId.value) return;
  const name = form.name.trim();
  if (!name || !form.birthDate) {
    duplicateHits.value = [];
    return;
  }
  try {
    const certNo = form.certNo.trim();
    duplicateHits.value = await checkFocusChildDuplicateApi(
      name,
      form.birthDate,
      certNo ? certNo.slice(-4) : undefined,
    );
  } catch {
    duplicateHits.value = [];
  }
}

function resetForm() {
  Object.assign(form, {
    birthDate: undefined,
    certNo: '',
    certType: undefined,
    className: '',
    deptId: deptOptions.value[0]?.deptId,
    disabilityTags: [],
    gender: undefined,
    guardianName: '',
    guardianPhone: '',
    guardianRelation: '',
    intakeDate: undefined,
    name: '',
    primaryUserId: undefined,
    remark: '',
    rescueEligible: '0',
  });
}

function openAdd() {
  editingId.value = null;
  editingRow.value = undefined;
  duplicateHits.value = [];
  resetForm();
  editOpen.value = true;
}

function openEdit(row: FocusChild) {
  editingId.value = row.id;
  editingRow.value = row;
  duplicateHits.value = [];
  Object.assign(form, {
    birthDate: row.birthDate || undefined,
    certNo: '',
    certType: row.certType || undefined,
    className: row.className ?? '',
    deptId: row.deptId ?? deptOptions.value[0]?.deptId,
    disabilityTags: row.disabilityTags
      ? row.disabilityTags.split(',').filter(Boolean)
      : [],
    gender: row.gender || undefined,
    guardianName: '',
    guardianPhone: '',
    guardianRelation: row.guardianRelation ?? '',
    intakeDate: row.intakeDate || undefined,
    name: row.name ?? '',
    primaryUserId: row.primaryUserId ?? undefined,
    remark: row.remark ?? '',
    rescueEligible: row.rescueEligible || '0',
  });
  editOpen.value = true;
}

async function submitEdit() {
  if (!form.name.trim()) {
    message.warning('请填写姓名');
    return;
  }
  if (!form.gender) {
    message.warning('请选择性别');
    return;
  }
  if (!form.birthDate) {
    message.warning('请选择出生日期');
    return;
  }
  if (!form.deptId) {
    message.warning('请选择归属部门');
    return;
  }
  if (!editingId.value && !form.primaryUserId) {
    message.warning('请选择主责教师/治疗师');
    return;
  }
  const payload: FocusChildForm = {
    birthDate: form.birthDate,
    certNo: form.certNo.trim() || undefined,
    certType: form.certType || undefined,
    className: form.className.trim(),
    deptId: form.deptId,
    disabilityTags: form.disabilityTags.join(','),
    gender: form.gender,
    guardianName: form.guardianName.trim() || undefined,
    guardianPhone: form.guardianPhone.trim() || undefined,
    guardianRelation: form.guardianRelation.trim(),
    intakeDate: form.intakeDate || undefined,
    name: form.name.trim(),
    primaryUserId: form.primaryUserId,
    remark: form.remark.trim(),
    rescueEligible: form.rescueEligible,
  };
  editSaving.value = true;
  try {
    if (editingId.value) {
      await updateFocusChildApi({ ...payload, id: editingId.value });
      message.success('档案已更新');
    } else {
      await addFocusChildApi(payload);
      message.success('建档成功');
    }
    editOpen.value = false;
    refreshKey.value++;
  } finally {
    editSaving.value = false;
  }
}

/* ===== 状态动作 ===== */
const actionOpen = ref(false);
const actionKind = ref<ActionKind>('pause');
const actionRow = ref<FocusChild>();
const actionReason = ref('');
const actionIgnore = ref(false);
const actionSubmitting = ref(false);
const actionCheckLoading = ref(false);
const actionCheck = ref<FocusChildArchiveCheck>();

const actionMeta = computed(() =>
  actionKind.value === 'resume'
    ? { needReason: false, okText: '确认', title: '恢复在训' }
    : ACTION_META[actionKind.value],
);

async function openAction(kind: ActionKind, row: FocusChild) {
  if (kind === 'resume') {
    Modal.confirm({
      content: `确认将「${row.name}」恢复为在训状态？（需知情同意仍有效）`,
      title: '恢复在训',
      onOk: async () => {
        await focusChildActionApi(row.id, 'resume');
        message.success('已恢复在训');
        refreshKey.value++;
      },
    });
    return;
  }
  actionKind.value = kind;
  actionRow.value = row;
  actionReason.value = '';
  actionIgnore.value = false;
  actionCheck.value = undefined;
  actionOpen.value = true;
  if (kind === 'archive') {
    actionCheckLoading.value = true;
    try {
      actionCheck.value = await getFocusChildArchiveCheckApi(row.id);
    } finally {
      actionCheckLoading.value = false;
    }
  }
}

async function submitAction() {
  const row = actionRow.value;
  if (!row) return;
  const kind = actionKind.value;
  const reason = actionReason.value.trim();
  if (actionMeta.value.needReason && !reason) {
    message.warning(kind === 'pause' ? '请填写暂停原因' : '请填写结案原因');
    return;
  }
  if (
    kind === 'archive' &&
    (actionCheck.value?.missing?.length ?? 0) > 0 &&
    !actionIgnore.value
  ) {
    message.warning('档案完整性检查未通过，请先勾选「确认忽略缺项」');
    return;
  }
  actionSubmitting.value = true;
  try {
    const res = await focusChildActionApi(row.id, kind, {
      ignoreIncomplete: kind === 'archive' ? actionIgnore.value : undefined,
      reason: reason || undefined,
    });
    if (kind === 'close') {
      const missing = res?.missing ?? [];
      if (missing.length > 0) {
        message.warning(
          `已结案；档案完整性缺项：${missing.map((m) => m.label).join('、')}`,
        );
      } else {
        message.success('已结案，档案完整性检查通过');
      }
    } else {
      message.success('操作成功');
    }
    actionOpen.value = false;
    refreshKey.value++;
  } finally {
    actionSubmitting.value = false;
  }
}

/* ===== 导出 ===== */
const exportOpen = ref(false);
const exportLoadingId = ref<null | number | string>(null);
const exportResult = ref<FocusChildExport>();

async function doExport(row: FocusChild) {
  exportLoadingId.value = row.id;
  try {
    const res = await exportFocusChildApi(row.id);
    exportResult.value = res;
    exportOpen.value = true;
  } finally {
    exportLoadingId.value = null;
  }
}

onMounted(async () => {
  await Promise.all([loadDicts(), loadOptions()]);
});
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="openAdd">新增档案</Button>
    </template>

    <template #name="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        {{ row.name }}
      </Button>
    </template>
    <template #gender="{ row }">{{ genderText(row.gender) }}</template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #consentStatus="{ row }">
      <BaseStatusTag
        :text="consentText(row.consentStatus)"
        :tone="CONSENT_TONE[row.consentStatus] ?? 'amber'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">详情</Button>
      <Button
        v-if="canEdit && row.status !== '4'"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canEdit && row.status === '1'"
        size="small"
        type="link"
        @click="openAction('pause', row)"
      >
        暂停
      </Button>
      <Button
        v-if="canEdit && row.status === '2'"
        size="small"
        type="link"
        @click="openAction('resume', row)"
      >
        恢复
      </Button>
      <Button
        v-if="canEdit && (row.status === '1' || row.status === '2')"
        size="small"
        type="link"
        @click="openAction('close', row)"
      >
        结案
      </Button>
      <Button
        v-if="canEdit && row.status === '3'"
        size="small"
        type="link"
        @click="openAction('archive', row)"
      >
        归档
      </Button>
      <Button
        v-if="canEdit && row.status !== '4'"
        danger
        size="small"
        type="link"
        @click="openAction('invalidate', row)"
      >
        作废
      </Button>
      <Button
        v-if="canExport"
        :loading="exportLoadingId === row.id"
        size="small"
        type="link"
        @click="doExport(row)"
      >
        导出
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 新增 / 编辑弹窗 -->
  <Modal
    v-model:open="editOpen"
    :confirm-loading="editSaving"
    :title="editingId ? '编辑儿童档案' : '新增儿童档案'"
    width="760px"
    @ok="submitEdit"
  >
    <Alert
      v-if="duplicateText"
      class="mb-3"
      :description="duplicateText"
      show-icon
      type="warning"
    />
    <Alert
      v-if="editingRow?.status === '1'"
      class="mb-3"
      message="敏感字段（证件号、监护人姓名、手机号）不回显明文，留空表示不修改；如需查看请到详情页「查看明文」并留审计。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem label="姓名" required>
          <Input
            v-model:value="form.name"
            :maxlength="50"
            placeholder="请输入姓名"
            @blur="runDuplicateCheck"
          />
        </FormItem>
        <FormItem label="性别" required>
          <Select
            v-model:value="form.gender"
            :options="genderSelectOptions"
            placeholder="请选择性别"
          />
        </FormItem>
        <FormItem label="出生日期" required>
          <DatePicker
            v-model:value="form.birthDate"
            class="w-full"
            placeholder="请选择出生日期"
            value-format="YYYY-MM-DD"
            @change="runDuplicateCheck"
          />
        </FormItem>
        <FormItem label="证件类型">
          <Select
            v-model:value="form.certType"
            allow-clear
            :options="CERT_TYPE_OPTIONS"
            placeholder="请选择证件类型"
          />
        </FormItem>
        <FormItem label="证件号">
          <Input
            v-model:value="form.certNo"
            :maxlength="30"
            :placeholder="
              editingId
                ? `当前 ${editingRow?.certNoMask ?? '未填写'}，留空不修改`
                : '请输入证件号（加密存储）'
            "
            @blur="runDuplicateCheck"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="障碍类别">
          <Select
            v-model:value="form.disabilityTags"
            mode="multiple"
            :options="disabilitySelectOptions"
            placeholder="可多选（视力/听力/言语/肢体/智力/精神/多重）"
          />
        </FormItem>
        <FormItem label="监护人姓名">
          <Input
            v-model:value="form.guardianName"
            :maxlength="50"
            :placeholder="
              editingId
                ? `当前 ${editingRow?.guardianNameMask ?? '未填写'}，留空不修改`
                : '请输入监护人姓名'
            "
          />
        </FormItem>
        <FormItem label="与儿童关系">
          <Input
            v-model:value="form.guardianRelation"
            :maxlength="20"
            placeholder="如：父亲 / 母亲"
          />
        </FormItem>
        <FormItem label="监护人手机号">
          <Input
            v-model:value="form.guardianPhone"
            :maxlength="20"
            :placeholder="
              editingId
                ? `当前 ${editingRow?.guardianPhoneMask ?? '未填写'}，留空不修改`
                : '请输入手机号'
            "
          />
        </FormItem>
        <FormItem label="归属部门" required>
          <Select
            v-model:value="form.deptId"
            :options="deptSelectOptions"
            placeholder="请选择归属部门"
          />
        </FormItem>
        <FormItem label="班级名称">
          <Input
            v-model:value="form.className"
            :maxlength="50"
            placeholder="如：小一班"
          />
        </FormItem>
        <FormItem label="主责教师/治疗师" required>
          <Select
            v-model:value="form.primaryUserId"
            :disabled="Boolean(editingId)"
            :options="userSelectOptions"
            placeholder="请选择主责教师或治疗师"
          />
        </FormItem>
        <FormItem label="救助资格">
          <Select
            v-model:value="form.rescueEligible"
            :options="RESCUE_OPTIONS"
            placeholder="请选择"
          />
        </FormItem>
        <FormItem label="入训日期">
          <DatePicker
            v-model:value="form.intakeDate"
            class="w-full"
            placeholder="请选择入训日期"
            value-format="YYYY-MM-DD"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="form.remark"
            :maxlength="500"
            :rows="2"
            placeholder="请输入备注"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 状态动作弹窗 -->
  <Modal
    v-model:open="actionOpen"
    :confirm-loading="actionSubmitting"
    :ok-text="actionMeta.okText"
    :ok-type="actionMeta.danger ? 'danger' : 'primary'"
    :title="`${actionMeta.title} · ${actionRow?.name ?? ''}（${actionRow?.childNo ?? ''}）`"
    width="560px"
    @ok="submitAction"
  >
    <Spin :spinning="actionCheckLoading">
      <template v-if="actionKind === 'archive' && actionCheck">
        <Alert
          v-if="actionCheck.passed"
          class="mb-3"
          message="档案完整性检查通过，可归档。归档后全档只读。"
          show-icon
          type="success"
        />
        <template v-else>
          <Alert
            class="mb-2"
            :description="`缺失项：${(actionCheck.missing ?? []).map((m) => m.label).join('、')}`"
            message="档案完整性检查未通过（缺项如下）"
            show-icon
            type="warning"
          />
          <div class="mb-3">
            <span class="mr-2">已齐备项：</span>
            <BaseStatusTag
              v-for="item in actionCheck.done ?? []"
              :key="item.code"
              class="mr-1"
              :text="item.label"
              tone="green"
            />
          </div>
          <p class="mb-4 text-sm text-orange-600">
            缺失项仅为提示，不阻断归档；确认忽略后归档动作将留痕（ignoreIncomplete=true）。
          </p>
          <label class="mb-3 flex cursor-pointer items-center gap-2">
            <input v-model="actionIgnore" type="checkbox" />
            <span>我已确认档案缺项，仍要强制归档</span>
          </label>
        </template>
      </template>
      <Alert
        v-if="actionKind === 'invalidate'"
        class="mb-3"
        message="作废后该儿童将从列表移除（软删）；存在已生效 / 执行中 / 待复评计划时将被拒绝。"
        show-icon
        type="warning"
      />
      <Form layout="vertical">
        <FormItem
          :label="
            actionMeta.needReason
              ? actionKind === 'pause'
                ? '暂停原因（必填）'
                : '结案原因（必填）'
              : actionMeta.title + '说明（选填）'
          "
          :required="actionMeta.needReason"
        >
          <Textarea
            v-model:value="actionReason"
            :maxlength="200"
            :rows="3"
            placeholder="请输入原因说明"
          />
        </FormItem>
      </Form>
    </Spin>
  </Modal>

  <!-- 导出结果弹窗 -->
  <Modal
    v-model:open="exportOpen"
    :footer="null"
    title="档案包已生成"
    width="560px"
  >
    <Alert
      class="mb-3"
      message="导出已写入审计（action=export）；下载链接为临时预签名链接，请勿转发。"
      show-icon
      type="success"
    />
    <div class="mb-2">
      <span class="text-gray-500">文件名：</span>{{ exportResult?.fileName }}
    </div>
    <div class="mb-2 break-all">
      <span class="text-gray-500">水印：</span>{{ exportResult?.watermark }}
    </div>
    <div class="mb-4"><span class="text-gray-500">有效期：</span>15 分钟</div>
    <Button
      v-if="exportResult?.url"
      :href="exportResult.url"
      target="_blank"
      type="primary"
    >
      下载档案包（PDF + JSON）
    </Button>
  </Modal>
</template>
