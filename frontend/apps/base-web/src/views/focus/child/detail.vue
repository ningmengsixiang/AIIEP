<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusChildArchiveCheck,
  FocusChildDetail,
  FocusChildExport,
  FocusChildMember,
  FocusChildSensitive,
  FocusChildUserOption,
} from '#/api/focus/child';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  exportFocusChildApi,
  focusChildActionApi,
  getFocusChildArchiveCheckApi,
  getFocusChildDetailApi,
  getFocusChildOptionsApi,
  getFocusChildSensitiveApi,
  saveFocusChildMembersApi,
} from '#/api/focus/child';
import { dictLabel, getDictsApi } from '#/api/system/dict';

defineOptions({ name: 'FocusChildDetail' });

type ActionKind = 'archive' | 'close' | 'invalidate' | 'pause' | 'resume';

const MEMBER_ROLE_OPTIONS = [
  { label: '教师', value: '1' },
  { label: '治疗师', value: '2' },
  { label: '医师', value: '3' },
  { label: '其他', value: '4' },
];
const CERT_TYPE_LABELS: Record<string, string> = {
  '1': '身份证',
  '2': '残疾证',
  '3': '诊断证明',
  '4': '其他',
};
const RESCUE_LABELS: Record<string, string> = {
  '0': '否',
  '1': '是',
  '2': '待申请',
};
const SOURCE_LABELS: Record<string, string> = {
  '1': '机构登记',
  '2': '转介转入',
};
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
const CONSENT_RECORD_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
  '3': 'amber',
  '4': 'blue',
};
const PLAN_TONE: Record<string, BaseTone> = {
  '0': 'brown',
  '1': 'amber',
  '2': 'orange',
  '3': 'teal',
  '4': 'green',
  '5': 'purple',
  '6': 'blue',
  '7': 'red',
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

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canEdit = computed(() => hasPerm('focus:child:edit'));
const canExport = computed(() => hasPerm('focus:child:export'));

const childId = computed(() => String(route.query.id ?? ''));
const loading = ref(false);
const detail = ref<FocusChildDetail>();

const childStatusDict = ref<DictDataItem[]>([]);
const consentStatusDict = ref<DictDataItem[]>([]);
const genderDict = ref<DictDataItem[]>([]);
const disabilityDict = ref<DictDataItem[]>([]);
const consentTypeDict = ref<DictDataItem[]>([]);
const consentRecordDict = ref<DictDataItem[]>([]);
const consentScopeDict = ref<DictDataItem[]>([]);
const planStatusDict = ref<DictDataItem[]>([]);
const planTypeDict = ref<DictDataItem[]>([]);
const userOptions = ref<FocusChildUserOption[]>([]);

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
function memberRoleText(value?: string) {
  return (
    MEMBER_ROLE_OPTIONS.find((o) => o.value === value)?.label ?? value ?? '-'
  );
}
function certTypeText(value?: string) {
  if (!value) return '-';
  return CERT_TYPE_LABELS[value] ?? value;
}
function rescueText(value?: string) {
  return RESCUE_LABELS[value ?? ''] ?? value ?? '-';
}
function sourceText(value?: string) {
  return SOURCE_LABELS[value ?? ''] ?? value ?? '-';
}
function scopeText(scope?: number) {
  if (!scope) return '-';
  const labels: string[] = [];
  for (const bit of [1, 2, 4]) {
    if ((scope & bit) === bit) {
      labels.push(dictLabel(consentScopeDict.value, String(bit)));
    }
  }
  return labels.join(' + ') || String(scope);
}

const isArchived = computed(() => detail.value?.status === '4');
const isEditable = computed(() => canEdit.value && !isArchived.value);

async function loadDetail() {
  if (!childId.value) {
    message.warning('缺少儿童档案 ID');
    return;
  }
  loading.value = true;
  try {
    detail.value = await getFocusChildDetailApi(childId.value);
  } catch {
    detail.value = undefined;
  } finally {
    loading.value = false;
  }
}

async function loadDicts() {
  const [
    statusDict,
    consentDict,
    genderDictData,
    disabilityDictData,
    consentTypeDictData,
    consentRecordDictData,
    consentScopeDictData,
    planStatusDictData,
    planTypeDictData,
  ] = await Promise.all([
    getDictsApi('focus_child_status').catch((): DictDataItem[] => []),
    getDictsApi('focus_consent_status').catch((): DictDataItem[] => []),
    getDictsApi('focus_gender').catch((): DictDataItem[] => []),
    getDictsApi('focus_disability_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_consent_type').catch((): DictDataItem[] => []),
    getDictsApi('focus_consent_record_status').catch((): DictDataItem[] => []),
    getDictsApi('focus_consent_scope').catch((): DictDataItem[] => []),
    getDictsApi('focus_plan_status').catch((): DictDataItem[] => []),
    getDictsApi('focus_plan_type').catch((): DictDataItem[] => []),
  ]);
  childStatusDict.value = statusDict;
  consentStatusDict.value = consentDict;
  genderDict.value = genderDictData;
  disabilityDict.value = disabilityDictData;
  consentTypeDict.value = consentTypeDictData;
  consentRecordDict.value = consentRecordDictData;
  consentScopeDict.value = consentScopeDictData;
  planStatusDict.value = planStatusDictData;
  planTypeDict.value = planTypeDictData;
}

async function loadOptions() {
  try {
    const res = await getFocusChildOptionsApi();
    userOptions.value = res.users;
  } catch {
    userOptions.value = [];
  }
}

/* ===== 团队成员 ===== */
const memberColumns = [
  { dataIndex: 'userName', key: 'userName', title: '姓名' },
  { dataIndex: 'memberRole', key: 'memberRole', title: '角色', width: 100 },
  { dataIndex: 'isPrimary', key: 'isPrimary', title: '主责', width: 90 },
  { dataIndex: 'remark', key: 'remark', title: '备注' },
];

const consentColumns = [
  { dataIndex: 'consentNo', key: 'consentNo', title: '同意编号', width: 150 },
  { dataIndex: 'consentType', key: 'consentType', title: '类型', width: 110 },
  { dataIndex: 'scope', key: 'scope', title: '授权范围', minWidth: 180 },
  { dataIndex: 'signTime', key: 'signTime', title: '签署时间', width: 170 },
  { dataIndex: 'expireDate', key: 'expireDate', title: '有效期至', width: 110 },
  { dataIndex: 'status', key: 'status', title: '状态', width: 100 },
];

const planColumns = [
  { dataIndex: 'planNo', key: 'planNo', title: '计划编号', width: 160 },
  { dataIndex: 'planType', key: 'planType', title: '类型', width: 90 },
  { dataIndex: 'versionNo', key: 'versionNo', title: '版本', width: 70 },
  { dataIndex: 'status', key: 'status', title: '状态', width: 100 },
  { dataIndex: 'cycleStart', key: 'cycleStart', title: '周期开始', width: 110 },
  { dataIndex: 'cycleEnd', key: 'cycleEnd', title: '周期结束', width: 110 },
  { dataIndex: 'isCurrent', key: 'isCurrent', title: '当前版本', width: 90 },
];

interface MemberRow {
  isPrimary: boolean;
  key: number;
  memberRole: string;
  remark: string;
  userId?: number | string;
}
let memberKeySeed = 1;
const membersOpen = ref(false);
const membersSaving = ref(false);
const memberRows = ref<MemberRow[]>([]);

function openMembers() {
  memberRows.value = (detail.value?.members ?? []).map((m) => ({
    isPrimary: m.isPrimary === '1',
    key: memberKeySeed++,
    memberRole: m.memberRole || '4',
    remark: m.remark ?? '',
    userId: m.userId,
  }));
  if (memberRows.value.length === 0) {
    memberRows.value.push({
      isPrimary: true,
      key: memberKeySeed++,
      memberRole: '1',
      remark: '',
      userId: undefined,
    });
  }
  membersOpen.value = true;
}

function addMemberRow() {
  memberRows.value.push({
    isPrimary: false,
    key: memberKeySeed++,
    memberRole: '1',
    remark: '',
    userId: undefined,
  });
}

function removeMemberRow(index: number) {
  memberRows.value.splice(index, 1);
}

function onMemberUserChange(row: MemberRow) {
  const u = userOptions.value.find((x) => x.userId === row.userId);
  if (u?.memberRole) {
    row.memberRole = u.memberRole;
  }
}

async function submitMembers() {
  const rows = memberRows.value.filter(
    (r) => r.userId !== undefined && r.userId !== '',
  );
  if (rows.length === 0) {
    message.warning('请至少添加一名团队成员');
    return;
  }
  if (!rows.some((r) => r.isPrimary)) {
    message.warning('必须保留至少一名主责教师或治疗师');
    return;
  }
  const ids = rows.map((r) => String(r.userId));
  if (new Set(ids).size !== ids.length) {
    message.warning('团队成员不能重复');
    return;
  }
  membersSaving.value = true;
  try {
    const members: FocusChildMember[] = rows.map((r) => ({
      isPrimary: r.isPrimary ? '1' : '0',
      memberRole: r.memberRole,
      remark: r.remark.trim(),
      userId: r.userId,
    }));
    await saveFocusChildMembersApi(childId.value, members);
    message.success('团队成员已保存');
    membersOpen.value = false;
    await loadDetail();
  } finally {
    membersSaving.value = false;
  }
}

/* ===== 状态动作 ===== */
const actionOpen = ref(false);
const actionKind = ref<ActionKind>('pause');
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

async function openAction(kind: ActionKind) {
  if (kind === 'resume') {
    Modal.confirm({
      content: `确认将「${detail.value?.name ?? ''}」恢复为在训状态？（需知情同意仍有效）`,
      title: '恢复在训',
      onOk: async () => {
        await focusChildActionApi(childId.value, 'resume');
        message.success('已恢复在训');
        await loadDetail();
      },
    });
    return;
  }
  actionKind.value = kind;
  actionReason.value = '';
  actionIgnore.value = false;
  actionCheck.value = undefined;
  actionOpen.value = true;
  if (kind === 'archive') {
    actionCheckLoading.value = true;
    try {
      actionCheck.value = await getFocusChildArchiveCheckApi(childId.value);
    } finally {
      actionCheckLoading.value = false;
    }
  }
}

async function submitAction() {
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
    const res = await focusChildActionApi(childId.value, kind, {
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
    await loadDetail();
  } finally {
    actionSubmitting.value = false;
  }
}

/* ===== 完整性检查 ===== */
const checkOpen = ref(false);
const checkLoading = ref(false);
const checkResult = ref<FocusChildArchiveCheck>();

async function runCheck() {
  checkOpen.value = true;
  checkLoading.value = true;
  try {
    checkResult.value = await getFocusChildArchiveCheckApi(childId.value);
  } finally {
    checkLoading.value = false;
  }
}

/* ===== 查看明文 ===== */
const sensitiveOpen = ref(false);
const sensitiveLoading = ref(false);
const sensitive = ref<FocusChildSensitive>();

async function viewSensitive() {
  sensitiveLoading.value = true;
  try {
    sensitive.value = await getFocusChildSensitiveApi(childId.value);
    sensitiveOpen.value = true;
  } finally {
    sensitiveLoading.value = false;
  }
}

/* ===== 导出 ===== */
const exportOpen = ref(false);
const exporting = ref(false);
const exportResult = ref<FocusChildExport>();

async function doExport() {
  exporting.value = true;
  try {
    exportResult.value = await exportFocusChildApi(childId.value);
    exportOpen.value = true;
  } finally {
    exporting.value = false;
  }
}

function backToList() {
  router.push('/focus/child/index');
}

onMounted(async () => {
  await Promise.all([loadDicts(), loadOptions()]);
  await loadDetail();
});
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="backToList">返回列表</Button>
      <span class="ml-2 text-base font-medium">
        {{ detail?.name ?? '儿童档案详情' }}
      </span>
      <BaseStatusTag
        v-if="detail"
        class="ml-2"
        :text="statusText(detail.status)"
        :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
      />
      <template v-if="detail && isEditable">
        <Button
          v-if="detail.status === '1'"
          class="ml-2"
          @click="openAction('pause')"
        >
          暂停
        </Button>
        <Button
          v-if="detail.status === '2'"
          class="ml-2"
          @click="openAction('resume')"
        >
          恢复在训
        </Button>
        <Button
          v-if="detail.status === '1' || detail.status === '2'"
          class="ml-2"
          @click="openAction('close')"
        >
          结案
        </Button>
        <Button
          v-if="detail.status === '3'"
          class="ml-2"
          @click="openAction('archive')"
        >
          归档
        </Button>
        <Button
          v-if="detail.status !== '4'"
          class="ml-2"
          danger
          @click="openAction('invalidate')"
        >
          作废
        </Button>
      </template>
      <Button
        v-if="detail"
        class="ml-2"
        :loading="checkLoading"
        @click="runCheck"
      >
        完整性检查
      </Button>
      <Button
        v-if="detail && canExport"
        class="ml-2"
        :loading="exporting"
        @click="doExport"
      >
        导出档案包
      </Button>
      <Button
        v-if="detail"
        class="ml-2"
        :loading="sensitiveLoading"
        @click="viewSensitive"
      >
        查看明文
      </Button>
      <span class="base-action-bar__tip">
        档案详情（F2.1）
        <template v-if="isArchived">· 已归档，全档只读（AC-18）</template>
      </span>
    </div>

    <Alert
      v-if="isArchived"
      class="mb-4"
      message="该档案已归档：任何字段不可修改；仍可执行完整性检查、导出与查看明文（均留审计）。"
      show-icon
      type="info"
    />

    <Spin :spinning="loading">
      <template v-if="detail">
        <Descriptions bordered :column="2" size="small">
          <DescriptionsItem label="儿童编号">
            {{ detail.childNo ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="姓名">
            {{ detail.name ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="性别">
            {{ genderText(detail.gender) }}
          </DescriptionsItem>
          <DescriptionsItem label="出生日期">
            {{ detail.birthDate ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="证件类型">
            {{ certTypeText(detail.certType) }}
          </DescriptionsItem>
          <DescriptionsItem label="证件号">
            {{ sensitive?.certNo ?? detail.certNoMask ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="障碍类别">
            {{ disabilityText(detail.disabilityTags) }}
          </DescriptionsItem>
          <DescriptionsItem label="监护人">
            {{ sensitive?.guardianName ?? detail.guardianNameMask ?? '-' }}
            <template v-if="detail.guardianRelation">
              （{{ detail.guardianRelation }}）
            </template>
          </DescriptionsItem>
          <DescriptionsItem label="监护人手机号">
            {{ sensitive?.guardianPhone ?? detail.guardianPhoneMask ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="归属部门">
            {{ detail.deptName ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="班级">
            {{ detail.className || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="主责教师/治疗师">
            {{ detail.primaryUserName ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="状态">
            <BaseStatusTag
              :text="statusText(detail.status)"
              :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
            />
          </DescriptionsItem>
          <DescriptionsItem label="同意状态">
            <BaseStatusTag
              :text="consentText(detail.consentStatus)"
              :tone="CONSENT_TONE[detail.consentStatus ?? ''] ?? 'amber'"
            />
          </DescriptionsItem>
          <DescriptionsItem label="救助资格">
            {{ rescueText(detail.rescueEligible) }}
          </DescriptionsItem>
          <DescriptionsItem label="来源">
            {{ sourceText(detail.source) }}
          </DescriptionsItem>
          <DescriptionsItem label="入训日期">
            {{ detail.intakeDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="建档时间">
            {{ detail.createTime || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="结案原因">
            {{ detail.closeReason || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="结案时间">
            {{ detail.closeTime || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="归档时间">
            {{ detail.archiveTime || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="备注" :span="2">
            {{ detail.remark || '-' }}
          </DescriptionsItem>
        </Descriptions>

        <div class="mt-5 mb-2 flex items-center gap-2">
          <span class="font-medium">个案团队成员（主责与负责关系）</span>
          <Button
            v-if="isEditable"
            size="small"
            type="link"
            @click="openMembers"
          >
            调整成员
          </Button>
        </div>
        <Table
          :columns="memberColumns"
          :data-source="detail.members ?? []"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'memberRole'">
              {{ memberRoleText(record.memberRole) }}
            </template>
            <template v-else-if="column.key === 'isPrimary'">
              <BaseStatusTag
                :text="record.isPrimary === '1' ? '主责' : '成员'"
                :tone="record.isPrimary === '1' ? 'green' : 'blue'"
              />
            </template>
          </template>
        </Table>

        <div class="mt-5 mb-2 font-medium">知情同意摘要</div>
        <Table
          :columns="consentColumns"
          :data-source="detail.consents ?? []"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'consentType'">
              {{ dictLabel(consentTypeDict, record.consentType) }}
            </template>
            <template v-else-if="column.key === 'scope'">
              {{ scopeText(record.scope) }}
            </template>
            <template v-else-if="column.key === 'status'">
              <BaseStatusTag
                :text="dictLabel(consentRecordDict, record.status)"
                :tone="CONSENT_RECORD_TONE[record.status ?? ''] ?? 'blue'"
              />
            </template>
          </template>
        </Table>

        <div class="mt-5 mb-2 font-medium">在训计划摘要</div>
        <Table
          :columns="planColumns"
          :data-source="detail.plans ?? []"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'planType'">
              {{ dictLabel(planTypeDict, record.planType) }}
            </template>
            <template v-else-if="column.key === 'status'">
              <BaseStatusTag
                :text="dictLabel(planStatusDict, record.status)"
                :tone="PLAN_TONE[record.status ?? ''] ?? 'blue'"
              />
            </template>
            <template v-else-if="column.key === 'isCurrent'">
              <BaseStatusTag
                :text="record.isCurrent === '1' ? '当前版本' : '历史版本'"
                :tone="record.isCurrent === '1' ? 'green' : 'brown'"
              />
            </template>
          </template>
        </Table>
      </template>
      <Alert
        v-else-if="!loading"
        message="未找到该儿童档案，或当前账号无权访问（越权访问已留痕审计）。"
        show-icon
        type="warning"
      />
    </Spin>

    <!-- 调整成员弹窗 -->
    <Modal
      v-model:open="membersOpen"
      :confirm-loading="membersSaving"
      title="调整团队成员（至少 1 名主责）"
      width="720px"
      @ok="submitMembers"
    >
      <div class="mb-2 text-sm text-gray-500">
        主责教师/治疗师将同步为该儿童的主责人；移出名单的成员自动软删。
      </div>
      <div
        v-for="(row, index) in memberRows"
        :key="row.key"
        class="mb-2 flex items-center gap-2"
      >
        <Select
          v-model:value="row.userId"
          class="min-w-44"
          :options="userSelectOptions"
          placeholder="选择用户"
          @change="onMemberUserChange(row)"
        />
        <Select
          v-model:value="row.memberRole"
          class="w-28"
          :options="MEMBER_ROLE_OPTIONS"
        />
        <label class="flex cursor-pointer items-center gap-1">
          <input v-model="row.isPrimary" type="checkbox" />
          <span>主责</span>
        </label>
        <Input
          v-model:value="row.remark"
          class="flex-1"
          :maxlength="200"
          placeholder="备注（选填）"
        />
        <Button danger size="small" type="link" @click="removeMemberRow(index)">
          移除
        </Button>
      </div>
      <Button size="small" type="dashed" @click="addMemberRow">
        + 添加成员
      </Button>
    </Modal>

    <!-- 状态动作弹窗 -->
    <Modal
      v-model:open="actionOpen"
      :confirm-loading="actionSubmitting"
      :ok-text="actionMeta.okText"
      :ok-type="actionMeta.danger ? 'danger' : 'primary'"
      :title="`${actionMeta.title} · ${detail?.name ?? ''}（${detail?.childNo ?? ''}）`"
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

    <!-- 完整性检查弹窗 -->
    <Modal
      v-model:open="checkOpen"
      :footer="null"
      title="档案完整性检查（F2.5 / F9.4）"
      width="620px"
    >
      <Spin :spinning="checkLoading">
        <template v-if="checkResult">
          <Alert
            class="mb-3"
            :message="
              checkResult.passed
                ? '全部检查项已齐备，可归档。'
                : `共 ${checkResult.missing?.length ?? 0} 项缺项（不阻断业务，归档时须确认忽略）`
            "
            show-icon
            :type="checkResult.passed ? 'success' : 'warning'"
          />
          <div class="mb-2 font-medium">已齐备</div>
          <div class="mb-4">
            <BaseStatusTag
              v-for="item in checkResult.done ?? []"
              :key="item.code"
              class="mr-1 mb-1"
              :text="item.label"
              tone="green"
            />
            <span v-if="(checkResult.done ?? []).length === 0">—</span>
          </div>
          <div class="mb-2 font-medium">缺项</div>
          <div class="mb-4">
            <template v-if="(checkResult.missing ?? []).length > 0">
              <div
                v-for="item in checkResult.missing ?? []"
                :key="item.code"
                class="mb-1"
              >
                <BaseStatusTag :text="item.label" tone="amber" />
                <span class="ml-2 text-sm text-gray-500">{{ item.hint }}</span>
              </div>
            </template>
            <span v-else>无</span>
          </div>
          <Button size="small" @click="runCheck">重新检查</Button>
        </template>
      </Spin>
    </Modal>

    <!-- 查看明文弹窗 -->
    <Modal
      v-model:open="sensitiveOpen"
      :footer="null"
      title="敏感字段明文"
      width="560px"
    >
      <Alert
        class="mb-3"
        message="本次查看已写入审计（action=view_field），请勿截图外传。"
        show-icon
        type="warning"
      />
      <Descriptions bordered :column="1" size="small">
        <DescriptionsItem label="证件号">
          {{ sensitive?.certNo || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="监护人姓名">
          {{ sensitive?.guardianName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="监护人手机号">
          {{ sensitive?.guardianPhone || '—' }}
        </DescriptionsItem>
      </Descriptions>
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
        <span class="text-gray-500">文件名：</span>
        {{ exportResult?.fileName }}
      </div>
      <div class="mb-2 break-all">
        <span class="text-gray-500">水印：</span>
        {{ exportResult?.watermark }}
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
  </BasePage>
</template>
