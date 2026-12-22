<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusChildArchiveCheck,
  FocusChildDetail,
  FocusChildExport,
  FocusChildMember,
  FocusChildProfile,
  FocusChildProfileGoal,
  FocusChildSensitive,
  FocusChildUserOption,
} from '#/api/focus/child';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Descriptions,
  DescriptionsItem,
  Empty,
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
  getFocusChildProfileApi,
  getFocusChildSensitiveApi,
  saveFocusChildMembersApi,
} from '#/api/focus/child';
import { dictLabel, getDictsApi } from '#/api/system/dict';

import AssessmentRadarChart from '../assessment/components/AssessmentRadarChart.vue';
import ChildTrendChart from './components/ChildTrendChart.vue';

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
const profile = ref<FocusChildProfile>();
const profileLoading = ref(false);
const activeTab = ref<'archive' | 'profile'>('profile');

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

async function loadProfile() {
  if (!childId.value) {
    return;
  }
  profileLoading.value = true;
  try {
    profile.value = await getFocusChildProfileApi(childId.value);
  } catch {
    profile.value = undefined;
  } finally {
    profileLoading.value = false;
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
    await Promise.all([loadDetail(), loadProfile()]);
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
        await Promise.all([loadDetail(), loadProfile()]);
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
    await Promise.all([loadDetail(), loadProfile()]);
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


/* ===== 360° 全景档案看板 ===== */
const dims = computed(() => profile.value?.dimensions ?? []);
const assessmentTrend = computed(() => profile.value?.assessmentTrend ?? []);
const trainingTrend = computed(() => profile.value?.trainingTrend ?? []);
const goals = computed(() => profile.value?.goals ?? []);
const reviews = computed(() => profile.value?.reviews ?? []);
const observations = computed(() => profile.value?.observations ?? []);
const recentSessions = computed(() => profile.value?.recentSessions ?? []);
const timeline = computed(() => (profile.value?.timeline ?? []).slice(0, 8));
const currentPlan = computed(() => profile.value?.currentPlan);

function num(value: null | number | string | undefined, fallback = 0) {
  if (value === null || value === undefined || value === '') {
    return fallback;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : fallback;
}

function fmtScore(value: null | number | string | undefined) {
  if (value === null || value === undefined || value === '') {
    return '—';
  }
  const parsed = num(value, Number.NaN);
  return Number.isFinite(parsed) ? parsed.toFixed(1) : String(value);
}

function fmtPct(value: null | number | string | undefined, digits = 0) {
  if (value === null || value === undefined || value === '') {
    return '—';
  }
  const parsed = num(value, Number.NaN);
  return Number.isFinite(parsed) ? `${parsed.toFixed(digits)}%` : String(value);
}

function shortDate(value?: string) {
  if (!value) return '—';
  return value.slice(5, 10).replace('-', '/');
}

function fullDate(value?: string) {
  return value ? value.slice(0, 10) : '—';
}

function timeOnly(value?: string) {
  return value && value.length >= 16 ? value.slice(11, 16) : '';
}

function durationText(seconds?: number) {
  const sec = seconds ?? 0;
  if (sec <= 0) return '0 秒';
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  if (m <= 0) return `${s} 秒`;
  return s > 0 ? `${m} 分 ${s} 秒` : `${m} 分`;
}

function deltaText(value: null | number | string | undefined) {
  if (value === null || value === undefined || value === '') return '—';
  const parsed = num(value);
  return `${parsed >= 0 ? '+' : ''}${parsed.toFixed(1)}`;
}

const ageText = computed(() => {
  const months = profile.value?.ageMonths ?? 0;
  if (months <= 0) return '—';
  const years = Math.floor(months / 12);
  const rest = months % 12;
  if (years <= 0) return `${rest} 个月`;
  return rest > 0 ? `${years} 岁 ${rest} 个月` : `${years} 岁`;
});

const stayDays = computed(() => {
  if (!detail.value?.intakeDate) return 0;
  const start = new Date(`${detail.value.intakeDate}T00:00:00`).getTime();
  if (Number.isNaN(start)) return 0;
  return Math.max(0, Math.floor((Date.now() - start) / 86_400_000));
});

const latestScoreText = computed(() => fmtScore(profile.value?.latestScore));
const baselineScoreText = computed(() => fmtScore(profile.value?.baselineScore));
const scoreDeltaNum = computed(() => num(profile.value?.scoreDelta));
const scoreDeltaText = computed(() =>
  profile.value?.latestScore ? deltaText(profile.value?.scoreDelta) : '待评估',
);
const hasAssessment = computed(() => assessmentTrend.value.length > 0);

const radarLabels = computed(() =>
  dims.value.map((d) => d.dimensionName || d.dimensionCode),
);
const radarSeries = computed(() => [
  {
    color: '#c4b5fd',
    name: '基线评估',
    values: dims.value.map((d) => num(d.baselineRatio)),
  },
  {
    color: '#6d4aff',
    name: '最新评估',
    values: dims.value.map((d) => num(d.latestRatio)),
  },
]);
const radarRawTexts = computed(() => [
  dims.value.map((d) => `${num(d.baselineRatio).toFixed(0)}%`),
  dims.value.map((d) => `${num(d.latestRatio).toFixed(0)}%`),
]);
const hasRadar = computed(
  () => dims.value.length >= 3 && assessmentTrend.value.length > 0,
);

const gaugeRadius = 62;
const gaugeCirc = 2 * Math.PI * gaugeRadius;
const gaugeScore = computed(() =>
  Math.max(0, Math.min(100, num(profile.value?.latestScore))),
);
const gaugeOffset = computed(() =>
  (gaugeCirc * (1 - gaugeScore.value / 100)).toFixed(1),
);

const levelCounts = computed(() => {
  const counts = { advantage: 0, growing: 0, steady: 0, support: 0 };
  for (const d of dims.value) {
    if (d.levelLabel === '优势表现') counts.advantage++;
    else if (d.levelLabel === '稳步发展') counts.steady++;
    else if (d.levelLabel === '持续提升') counts.growing++;
    else if (d.levelLabel === '重点支持') counts.support++;
  }
  return counts;
});

const improvedCount = computed(
  () => dims.value.filter((d) => num(d.delta) > 0).length,
);
const topImproved = computed(() =>
  [...dims.value]
    .filter((d) => num(d.delta) > 0)
    .sort((a, b) => num(b.delta) - num(a.delta))
    .slice(0, 3),
);

const insights = computed<string[]>(() => {
  const list: string[] = [];
  const p = profile.value;
  if (!p) return list;
  if (p.latestScore && p.baselineScore) {
    const diff = num(p.scoreDelta);
    if (diff > 0) {
      list.push(
        `综合发展得分由基线 ${fmtScore(p.baselineScore)} 提升至 ${fmtScore(p.latestScore)}，净增 ${diff.toFixed(1)} 分，成长曲线整体向上。`,
      );
    } else if (diff < 0) {
      list.push(
        `综合发展得分较基线回落 ${Math.abs(diff).toFixed(1)} 分，建议复核目标难度与训练强度。`,
      );
    } else {
      list.push(
        `综合发展得分与基线持平（${fmtScore(p.latestScore)} 分），建议关注下一阶段训练迁移效果。`,
      );
    }
  }
  if (dims.value.length > 0) {
    const topNames = topImproved.value.map((d) => d.dimensionName).join('、');
    list.push(
      improvedCount.value > 0
        ? `${dims.value.length} 个能力维度中 ${improvedCount.value} 项较基线提升${topNames ? `，${topNames}进步最明显` : ''}。`
        : '各能力维度较基线保持稳定，可继续巩固优势表现。',
    );
  }
  if ((p.totalSessions ?? 0) > 0) {
    list.push(
      `已累计完成 ${p.totalSessions} 次训练、${p.totalMinutes} 分钟，坚持 ${p.trainingDays} 个训练日，训练完成率 ${fmtPct(p.completionRate)}。`,
    );
  }
  if ((p.totalGoalCount ?? 0) > 0) {
    list.push(
      `当前计划共 ${p.totalGoalCount} 项目标，已达成 ${p.achievedGoalCount ?? 0} 项${p.goalRate ? `，阶段达成率 ${fmtPct(p.goalRate, 1)}` : ''}。`,
    );
  }
  return list.slice(0, 4);
});

const assessmentLabels = computed(() =>
  assessmentTrend.value.map((p) => shortDate(p.assessDate)),
);
const assessmentValues = computed(() =>
  assessmentTrend.value.map((p) => num(p.totalScore)),
);
const assessmentNodes = computed(() =>
  assessmentTrend.value.map((p, index, arr) => ({
    ...p,
    delta:
      index > 0
        ? num(p.totalScore) - num(arr[index - 1]?.totalScore)
        : null,
  })),
);

const trainingLabels = computed(() => trainingTrend.value.map((w) => w.label));
const trainingValues = computed(() => trainingTrend.value.map((w) => w.minutes));

const planProgressPct = computed(() =>
  Math.max(0, Math.min(100, num(profile.value?.goalRate))),
);

function goalState(goal: FocusChildProfileGoal) {
  if (goal.status === '3') return 'done';
  if (goal.status === '4' || goal.achieveLevel === '3') return 'risk';
  if (goal.status === '2' || goal.achieveLevel === '2') return 'doing';
  return 'idle';
}

function goalBadge(goal: FocusChildProfileGoal) {
  if (goal.achieveLabel) return goal.achieveLabel;
  return goal.statusLabel || '待评量';
}

const TIMELINE_ICONS: Record<string, string> = {
  assessment: '📋',
  intake: '🌱',
  observation: '👀',
  plan: '🎯',
  report: '📄',
  review: '✅',
  training: '🧩',
};

function timelineIcon(type?: string) {
  return TIMELINE_ICONS[type ?? ''] ?? '•';
}


function backToList() {
  router.push('/focus/child/index');
}

onMounted(async () => {
  await Promise.all([loadDicts(), loadOptions()]);
  await Promise.all([loadDetail(), loadProfile()]);
});
</script><template>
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
        儿童 360° 档案（F2.1）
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

    <div class="prof-tabs">
      <button
        class="prof-tab"
        :class="{ 'is-active': activeTab === 'profile' }"
        type="button"
        @click="activeTab = 'profile'"
      >
        <span class="prof-tab__badge">360°</span>
        全景发展档案
      </button>
      <button
        class="prof-tab"
        :class="{ 'is-active': activeTab === 'archive' }"
        type="button"
        @click="activeTab = 'archive'"
      >
        基础档案与团队成员
      </button>
      <span class="prof-tabs__hint">
        实时聚合评估、计划、训练、评量与观察记录
      </span>
    </div>

    <Spin :spinning="loading || profileLoading">
      <template v-if="detail">
        <!-- ==================== 360° 全景发展档案 ==================== -->
        <div v-if="activeTab === 'profile'" class="prof-view">
          <!-- 档案头卡 -->
          <section class="prof-hero">
            <div class="prof-hero__orb prof-hero__orb--one"></div>
            <div class="prof-hero__orb prof-hero__orb--two"></div>
            <div class="prof-hero__profile">
              <div class="prof-hero__avatar">
                <span>{{ detail.name?.slice(0, 1) ?? '儿' }}</span>
                <em>360°</em>
              </div>
              <div class="prof-hero__info">
                <div class="prof-hero__title-row">
                  <h1>{{ detail.name ?? '儿童档案' }}</h1>
                  <span class="prof-hero__id">{{ detail.childNo ?? '—' }}</span>
                  <BaseStatusTag
                    :text="statusText(detail.status)"
                    :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
                  />
                </div>
                <div class="prof-hero__tags">
                  <span class="prof-hero__tag">{{ genderText(detail.gender) }} · {{ ageText }}</span>
                  <span class="prof-hero__tag">{{ detail.className || '未分班' }}</span>
                  <span class="prof-hero__tag">主责 {{ detail.primaryUserName || '待分配' }}</span>
                  <span class="prof-hero__tag">入训 {{ stayDays }} 天</span>
                </div>
                <div class="prof-hero__sub">
                  <span>{{ detail.deptName || '康复科' }}</span>
                  <span>知情同意：{{ consentText(detail.consentStatus) }}</span>
                  <span>救助资格：{{ rescueText(detail.rescueEligible) }}</span>
                  <span>入训日期：{{ detail.intakeDate || '—' }}</span>
                </div>
              </div>
            </div>

            <div class="prof-hero__stats">
              <div class="prof-hero__stat prof-hero__stat--primary">
                <span>综合发展得分</span>
                <strong>{{ latestScoreText }}</strong>
                <em v-if="hasAssessment">较基线 {{ scoreDeltaText }}</em>
                <em v-else>待完成评估</em>
              </div>
              <div class="prof-hero__stat">
                <span>累计训练</span>
                <strong>{{ profile?.totalSessions ?? 0 }}<i>次</i></strong>
                <em>{{ profile?.totalMinutes ?? 0 }} 分钟 · {{ profile?.trainingDays ?? 0 }} 个训练日</em>
              </div>
              <div class="prof-hero__stat">
                <span>目标达成率</span>
                <strong>{{ fmtPct(profile?.goalRate, 1) }}</strong>
                <em>{{ profile?.achievedGoalCount ?? 0 }} / {{ profile?.totalGoalCount ?? 0 }} 项目标已达成</em>
              </div>
              <div class="prof-hero__stat">
                <span>全维记录</span>
                <strong>{{ profile?.assessmentCount ?? 0 }}<i>评估</i> · {{ reviews.length }}<i>评量</i></strong>
                <em>{{ profile?.observationCount ?? 0 }} 条观察 · {{ profile?.reportCount ?? 0 }} 份报告</em>
              </div>
            </div>
          </section>

          <!-- 360° 全景分析 -->
          <div class="prof-section-head">
            <div>
              <span class="prof-section-head__eyebrow">360° OVERVIEW</span>
              <h2>360° 全景分析</h2>
            </div>
            <p>九大能力维度横向对比，一屏看清优势表现、成长变化与支持重点</p>
          </div>

          <section class="prof-grid-360">
            <div class="prof-card prof-radar-card">
              <div class="prof-card__head">
                <div>
                  <h3>九维能力雷达</h3>
                  <p>基线评估 vs 最新评估 · 各维度表现率 0–100</p>
                </div>
                <div class="prof-legend">
                  <span><i style="background: #c4b5fd"></i>基线</span>
                  <span><i style="background: #6d4aff"></i>最新</span>
                </div>
              </div>
              <div v-if="hasRadar" class="prof-radar-wrap">
                <AssessmentRadarChart
                  :labels="radarLabels"
                  :raw-texts="radarRawTexts"
                  :series="radarSeries"
                />
              </div>
              <Empty v-else description="暂无已完成评估，无法生成能力雷达" />

              <div v-if="dims.length" class="prof-dim-grid">
                <div
                  v-for="d in dims"
                  :key="d.dimensionCode"
                  class="prof-dim-tile"
                >
                  <div class="prof-dim-tile__top">
                    <span>{{ d.dimensionName }}</span>
                    <em>{{ d.levelLabel || '待评估' }}</em>
                  </div>
                  <div class="prof-dim-tile__score">
                    <strong>{{ Math.round(num(d.latestRatio)) }}%</strong>
                    <span>基线 {{ Math.round(num(d.baselineRatio)) }}%</span>
                    <i :class="{ up: num(d.delta) > 0, down: num(d.delta) < 0 }">
                      {{ num(d.delta) > 0 ? `↑${Math.round(num(d.delta))}` : num(d.delta) < 0 ? `↓${Math.round(Math.abs(num(d.delta)))}` : '持平' }}
                    </i>
                  </div>
                  <div class="prof-dim-tile__bar">
                    <span :style="{ width: `${Math.max(2, num(d.latestRatio))}%` }"></span>
                  </div>
                </div>
              </div>
            </div>

            <div class="prof-side">
              <div class="prof-card prof-gauge-card">
                <div class="prof-card__head">
                  <div>
                    <h3>综合发展指数</h3>
                    <p>基于最新一次已完成评估</p>
                  </div>
                  <span
                    v-if="hasAssessment && scoreDeltaNum > 0"
                    class="prof-chip prof-chip--green"
                  >
                    ↑ {{ scoreDeltaText }}
                  </span>
                  <span
                    v-else-if="hasAssessment && scoreDeltaNum < 0"
                    class="prof-chip prof-chip--red"
                  >
                    ↓ {{ Math.abs(scoreDeltaNum).toFixed(1) }}
                  </span>
                </div>
                <div class="prof-gauge">
                  <div class="prof-gauge__ring">
                    <svg aria-label="综合发展得分" role="img" viewBox="0 0 160 160">
                      <defs>
                        <linearGradient id="profGaugeGrad" x1="0" x2="1" y1="0" y2="1">
                          <stop offset="0%" stop-color="#8b5cf6" />
                          <stop offset="100%" stop-color="#4f46e5" />
                        </linearGradient>
                      </defs>
                      <circle class="prof-gauge__track" cx="80" cy="80" :r="gaugeRadius" />
                      <circle
                        class="prof-gauge__bar"
                        cx="80"
                        cy="80"
                        :r="gaugeRadius"
                        :stroke-dasharray="gaugeCirc"
                        :stroke-dashoffset="gaugeOffset"
                        transform="rotate(-90 80 80)"
                      />
                    </svg>
                    <div class="prof-gauge__label">
                      <strong>{{ hasAssessment ? latestScoreText : '—' }}</strong>
                      <span>综合得分 / 100</span>
                    </div>
                  </div>
                  <div class="prof-gauge__meta">
                    <div class="prof-gauge__from">
                      <span>基线 {{ baselineScoreText }}</span>
                      <i>→</i>
                      <span>最新 {{ latestScoreText }}</span>
                    </div>
                    <div class="prof-level-pills">
                      <span class="is-advantage">优势 {{ levelCounts.advantage }}</span>
                      <span class="is-steady">稳步 {{ levelCounts.steady }}</span>
                      <span class="is-growing">提升 {{ levelCounts.growing }}</span>
                      <span class="is-support">支持 {{ levelCounts.support }}</span>
                    </div>
                    <p class="prof-gauge__summary">
                      {{ improvedCount > 0 ? `${dims.length} 项维度中 ${improvedCount} 项较基线提升` : '各维度表现较基线保持稳定' }}
                    </p>
                  </div>
                </div>
                <ul v-if="insights.length" class="prof-insights">
                  <li v-for="(line, index) in insights.slice(0, 2)" :key="index">
                    <span class="prof-insights__dot"></span>
                    <span>{{ line }}</span>
                  </li>
                </ul>
              </div>

              <div class="prof-card prof-top-card">
                <div class="prof-card__head">
                  <div>
                    <h3>进步最快维度</h3>
                    <p>较基线提升百分点 Top 3</p>
                  </div>
                </div>
                <div v-if="topImproved.length" class="prof-top-list">
                  <div
                    v-for="(d, index) in topImproved"
                    :key="d.dimensionCode"
                    class="prof-top-item"
                  >
                    <div class="prof-top-item__rank">{{ index + 1 }}</div>
                    <div class="prof-top-item__body">
                      <div class="prof-top-item__row">
                        <strong>{{ d.dimensionName }}</strong>
                        <span>{{ fmtScore(d.baselineRatio) }}% → {{ fmtScore(d.latestRatio) }}%</span>
                        <em>+{{ fmtScore(d.delta) }}</em>
                      </div>
                      <div class="prof-top-item__bar">
                        <span :style="{ width: `${Math.max(10, num(d.latestRatio))}%` }"></span>
                      </div>
                    </div>
                  </div>
                </div>
                <div v-else class="prof-empty-text">暂无维度提升数据</div>
              </div>

              <div class="prof-card prof-record-card">
                <div class="prof-records">
                  <div><span>能力评估</span><strong>{{ profile?.assessmentCount ?? 0 }}<i>次</i></strong></div>
                  <div><span>训练完成</span><strong>{{ profile?.totalSessions ?? 0 }}<i>次</i></strong></div>
                  <div><span>阶段评量</span><strong>{{ reviews.length }}<i>次</i></strong></div>
                  <div><span>观察记录</span><strong>{{ profile?.observationCount ?? 0 }}<i>条</i></strong></div>
                  <div><span>成长报告</span><strong>{{ profile?.reportCount ?? 0 }}<i>份</i></strong></div>
                  <div><span>训练安排</span><strong>{{ currentPlan?.itemCount ?? 0 }}<i>项</i></strong></div>
                </div>
              </div>
            </div>
          </section>

          <!-- 变化跟踪曲线 -->
          <div class="prof-section-head">
            <div>
              <span class="prof-section-head__eyebrow">GROWTH TRACKING</span>
              <h2>变化跟踪曲线</h2>
            </div>
            <p>用评估曲线看能力发展，用训练曲线看投入与坚持</p>
          </div>

          <section class="prof-grid-2">
            <div class="prof-card prof-chart-card">
              <div class="prof-card__head">
                <div>
                  <h3>能力发展曲线</h3>
                  <p>各评估节点综合得分变化（满分 100 分）</p>
                </div>
                <div v-if="hasAssessment" class="prof-trend-badge">
                  <span>{{ baselineScoreText }}</span>
                  <i>→</i>
                  <strong>{{ latestScoreText }}</strong>
                  <em :class="{ down: scoreDeltaNum < 0 }">{{ scoreDeltaText }}</em>
                </div>
              </div>
              <ChildTrendChart
                v-if="hasAssessment"
                color="#6d4aff"
                :labels="assessmentLabels"
                :max="100"
                :values="assessmentValues"
                unit=""
              />
              <Empty v-else description="暂无已完成评估" />

              <div v-if="assessmentNodes.length" class="prof-assess-nodes">
                <div
                  v-for="node in assessmentNodes"
                  :key="node.assessmentId"
                  class="prof-assess-node"
                >
                  <span class="prof-assess-node__dot"></span>
                  <div class="prof-assess-node__body">
                    <span>{{ node.assessTypeLabel }} · {{ fullDate(node.assessDate) }}</span>
                    <strong>
                      {{ fmtScore(node.totalScore) }} 分
                      <em
                        v-if="node.delta !== null"
                        :class="{ down: node.delta < 0 }"
                      >
                        {{ deltaText(node.delta) }}
                      </em>
                    </strong>
                    <small>{{ node.assessmentNo }}</small>
                  </div>
                </div>
              </div>
            </div>

            <div class="prof-card prof-chart-card">
              <div class="prof-card__head">
                <div>
                  <h3>训练投入曲线</h3>
                  <p>近 8 周每周完成训练时长（分钟）</p>
                </div>
                <div class="prof-mini-total">
                  <strong>{{ profile?.totalMinutes ?? 0 }}</strong>
                  <span>累计分钟</span>
                </div>
              </div>
              <ChildTrendChart
                v-if="trainingTrend.length"
                color="#f59e0b"
                :labels="trainingLabels"
                :values="trainingValues"
                unit=""
              />
              <div class="prof-train-summary">
                <div><span>累计训练</span><strong>{{ profile?.totalSessions ?? 0 }} 次</strong></div>
                <div><span>训练时长</span><strong>{{ profile?.totalMinutes ?? 0 }} 分钟</strong></div>
                <div><span>训练日</span><strong>{{ profile?.trainingDays ?? 0 }} 天</strong></div>
                <div><span>完成率</span><strong>{{ fmtPct(profile?.completionRate, 1) }}</strong></div>
              </div>
              <div class="prof-week-pills">
                <div
                  v-for="week in trainingTrend.slice(-4)"
                  :key="week.weekStart"
                  class="prof-week-pill"
                >
                  <span>{{ week.label }} 当周</span>
                  <strong>{{ week.sessionCount }} 次 · {{ week.minutes }} 分钟</strong>
                </div>
              </div>
            </div>
          </section>

          <!-- 训练计划与近期训练 -->
          <div class="prof-section-head">
            <div>
              <span class="prof-section-head__eyebrow">INDIVIDUALIZED PLAN</span>
              <h2>个别化训练计划</h2>
            </div>
            <p>当前执行版本、目标达成进度与最近训练表现</p>
          </div>

          <section class="prof-grid-plan">
            <div class="prof-card prof-plan-card">
              <div class="prof-card__head">
                <div>
                  <h3>当前计划与目标</h3>
                  <p v-if="currentPlan">
                    {{ currentPlan.planNo }} · {{ currentPlan.planTypeLabel }} · 第 {{ currentPlan.versionNo }} 版
                  </p>
                </div>
                <span v-if="currentPlan" class="prof-chip prof-chip--purple">
                  {{ currentPlan.statusLabel }}
                </span>
              </div>
              <template v-if="currentPlan">
                <div class="prof-plan-summary">
                  {{ currentPlan.summary || '暂无计划摘要' }}
                </div>
                <div class="prof-plan-meta">
                  <div>
                    <span>执行周期</span>
                    <strong>{{ fullDate(currentPlan.cycleStart) }} ~ {{ fullDate(currentPlan.cycleEnd) }}</strong>
                  </div>
                  <div>
                    <span>训练安排</span>
                    <strong>{{ currentPlan.itemCount ?? 0 }} 项<em>运行中 {{ currentPlan.runningItemCount ?? 0 }} 项</em></strong>
                  </div>
                  <div>
                    <span>目标达成率</span>
                    <strong>{{ fmtPct(profile?.goalRate, 1) }}</strong>
                  </div>
                  <div>
                    <span>下一次复评</span>
                    <strong>{{ currentPlan.nextReviewDate ? fullDate(currentPlan.nextReviewDate) : '待排期' }}</strong>
                  </div>
                </div>
                <div class="prof-plan-progress">
                  <span :style="{ width: `${planProgressPct}%` }"></span>
                </div>
                <div class="prof-goals">
                  <div class="prof-goals__head">
                    <span>个别化目标</span>
                    <em>{{ profile?.achievedGoalCount ?? 0 }} / {{ profile?.totalGoalCount ?? 0 }} 已达成</em>
                  </div>
                  <div
                    v-for="goal in goals"
                    :key="goal.id"
                    class="prof-goal"
                    :class="`is-${goalState(goal)}`"
                  >
                    <div class="prof-goal__icon">
                      {{ goal.status === '3' ? '✓' : goal.status === '2' ? '◐' : '○' }}
                    </div>
                    <div class="prof-goal__body">
                      <div class="prof-goal__title">
                        <strong>{{ goal.goalNo }}</strong>
                        <span>{{ goal.goalDesc }}</span>
                      </div>
                      <div class="prof-goal__meta">
                        <span v-if="goal.dimensionName" class="prof-goal__dim">
                          {{ goal.dimensionName }}
                        </span>
                        <span v-if="goal.baselineValue || goal.targetValue">
                          基线 {{ goal.baselineValue || '—' }} → 目标 {{ goal.targetValue || '—' }}
                        </span>
                        <span class="prof-goal__badge">{{ goalBadge(goal) }}</span>
                      </div>
                    </div>
                  </div>
                  <div v-if="!goals.length" class="prof-empty-text">当前计划暂未维护个别化目标</div>
                </div>
              </template>
              <Empty v-else description="暂无个别化训练计划" />
            </div>

            <div class="prof-card prof-session-card">
              <div class="prof-card__head">
                <div>
                  <h3>近期训练记录</h3>
                  <p>最近完成的训练场次与表现</p>
                </div>
                <span class="prof-chip">{{ profile?.totalSessions ?? 0 }} 次累计</span>
              </div>
              <div v-if="recentSessions.length" class="prof-sessions">
                <div
                  v-for="session in recentSessions.slice(0, 5)"
                  :key="session.id"
                  class="prof-session"
                >
                  <div class="prof-session__icon">✦</div>
                  <div class="prof-session__body">
                    <div class="prof-session__title">
                      <strong>{{ session.levelName || '训练任务' }}</strong>
                      <span>{{ fullDate(session.startTime) }} {{ timeOnly(session.startTime) }}</span>
                    </div>
                    <div class="prof-session__meta">
                      <span>{{ durationText(session.durationSec) }}</span>
                      <span v-if="session.planItemNo">{{ session.planItemNo }}</span>
                      <span
                        v-if="num(session.accuracy) > 0"
                        class="prof-session__ok"
                      >
                        准确率 {{ session.accuracy }}%
                      </span>
                    </div>
                  </div>
                </div>
              </div>
              <Empty v-else description="暂无已完成训练记录" />
            </div>
          </section>

          <!-- 成长观察与时间轴 -->
          <div class="prof-section-head">
            <div>
              <span class="prof-section-head__eyebrow">GROWTH STORY</span>
              <h2>成长观察与时间轴</h2>
            </div>
            <p>把课堂、训练、家庭里的关键瞬间，串成儿童完整的成长故事</p>
          </div>

          <section class="prof-grid-2">
            <div class="prof-card prof-obs-card">
              <div class="prof-card__head">
                <div>
                  <h3>观察记录</h3>
                  <p>课堂、训练与家庭场景中的真实表现</p>
                </div>
                <span class="prof-chip">{{ profile?.observationCount ?? 0 }} 条</span>
              </div>
              <div v-if="observations.length" class="prof-obs-list">
                <div
                  v-for="obs in observations.slice(0, 4)"
                  :key="obs.id"
                  class="prof-obs"
                >
                  <div class="prof-obs__head">
                    <span class="prof-obs__scene" :class="`scene-${obs.scene}`">
                      {{ obs.sceneLabel }}
                    </span>
                    <span class="prof-obs__meta">
                      {{ fullDate(obs.obsTime) }} · {{ obs.recorderName || '记录人' }}
                    </span>
                  </div>
                  <p>{{ obs.content }}</p>
                </div>
              </div>
              <Empty v-else description="暂无观察记录" />
            </div>

            <div class="prof-card prof-timeline-card">
              <div class="prof-card__head">
                <div>
                  <h3>成长时间轴</h3>
                  <p>从入训建档到每一次评估、计划与训练里程碑</p>
                </div>
              </div>
              <div v-if="timeline.length" class="prof-timeline">
                <div
                  v-for="item in timeline"
                  :key="`${item.occurredAt}-${item.type}-${item.title}`"
                  class="prof-timeline__item"
                >
                  <div class="prof-timeline__icon" :class="`type-${item.type}`">
                    {{ timelineIcon(item.type) }}
                  </div>
                  <div class="prof-timeline__body">
                    <div class="prof-timeline__head">
                      <strong>{{ item.title }}</strong>
                      <span>{{ fullDate(item.occurredAt) }} {{ timeOnly(item.occurredAt) }}</span>
                    </div>
                    <p>{{ item.description }}</p>
                  </div>
                </div>
              </div>
              <Empty v-else description="暂无成长事件" />
            </div>
          </section>
        </div>

        <!-- ==================== 基础档案与团队成员 ==================== -->
        <div v-else class="prof-card archive-panel">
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
        </div>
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
                : `${actionMeta.title}说明（选填）`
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
<style scoped>
/* ==================== 儿童 360° 全景档案 ==================== */
.prof-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
}

.prof-tab {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 8px 18px;
  font-size: 13px;
  font-weight: 600;
  color: #6b6488;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e8e3f8;
  border-radius: 999px;
  transition: all 0.18s ease;
}

.prof-tab:hover {
  color: #5b3df5;
  border-color: #c9bdf9;
}

.prof-tab.is-active {
  color: #fff;
  background: linear-gradient(135deg, #6d4aff 0%, #8b5cf6 100%);
  border-color: transparent;
  box-shadow: 0 8px 18px rgb(109 74 255 / 24%);
}

.prof-tab__badge {
  padding: 1px 8px;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.4px;
  background: rgb(109 74 255 / 10%);
  border-radius: 999px;
}

.prof-tab.is-active .prof-tab__badge {
  background: rgb(255 255 255 / 22%);
}

.prof-tabs__hint {
  margin-left: auto;
  font-size: 12px;
  color: #9a94b2;
}

.prof-view {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* ---------- 头卡 ---------- */
.prof-hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(360px, 1fr);
  gap: 20px;
  align-items: center;
  padding: 24px 28px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(circle at 82% 8%, rgb(255 255 255 / 18%) 0, transparent 34%),
    linear-gradient(120deg, #3f26c9 0%, #5c3bf0 42%, #8a6bff 100%);
  border-radius: 24px;
  box-shadow: 0 18px 40px rgb(75 46 214 / 24%);
}

.prof-hero__orb {
  position: absolute;
  pointer-events: none;
  background: rgb(255 255 255 / 10%);
  border-radius: 50%;
  filter: blur(2px);
}

.prof-hero__orb--one {
  top: -70px;
  right: -30px;
  width: 220px;
  height: 220px;
}

.prof-hero__orb--two {
  bottom: -90px;
  left: 32%;
  width: 190px;
  height: 190px;
  background: rgb(255 255 255 / 7%);
}

.prof-hero__profile {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 18px;
  align-items: center;
  min-width: 0;
}

.prof-hero__avatar {
  position: relative;
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 92px;
  height: 92px;
  background: linear-gradient(145deg, rgb(255 255 255 / 32%), rgb(255 255 255 / 12%));
  border: 3px solid rgb(255 255 255 / 55%);
  border-radius: 28px;
  box-shadow:
    inset 0 1px 0 rgb(255 255 255 / 45%),
    0 12px 24px rgb(32 16 112 / 26%);
}

.prof-hero__avatar span {
  font-size: 40px;
  font-weight: 800;
  line-height: 1;
  text-shadow: 0 4px 10px rgb(32 16 112 / 30%);
}

.prof-hero__avatar em {
  position: absolute;
  right: -10px;
  bottom: -8px;
  padding: 3px 9px;
  font-size: 11px;
  font-style: normal;
  font-weight: 800;
  color: #5132e0;
  background: #fff;
  border-radius: 999px;
  box-shadow: 0 4px 10px rgb(32 16 112 / 24%);
}

.prof-hero__info {
  min-width: 0;
}

.prof-hero__title-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.prof-hero__title-row h1 {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
  letter-spacing: 0.5px;
}

.prof-hero__id {
  padding: 2px 10px;
  font-size: 12px;
  font-weight: 600;
  background: rgb(255 255 255 / 16%);
  border: 1px solid rgb(255 255 255 / 22%);
  border-radius: 999px;
}

.prof-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.prof-hero__tag {
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 600;
  background: rgb(255 255 255 / 14%);
  border: 1px solid rgb(255 255 255 / 16%);
  border-radius: 8px;
}

.prof-hero__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin-top: 12px;
  font-size: 12px;
  color: rgb(255 255 255 / 78%);
}

.prof-hero__stats {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.prof-hero__stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 12px 14px;
  background: rgb(255 255 255 / 12%);
  border: 1px solid rgb(255 255 255 / 20%);
  border-radius: 16px;
  backdrop-filter: blur(4px);
}

.prof-hero__stat--primary {
  background: rgb(255 255 255 / 22%);
  border-color: rgb(255 255 255 / 38%);
}

.prof-hero__stat span {
  font-size: 11px;
  color: rgb(255 255 255 / 78%);
}

.prof-hero__stat strong {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.15;
}

.prof-hero__stat strong i {
  margin-left: 3px;
  font-size: 12px;
  font-style: normal;
  font-weight: 600;
  opacity: 0.86;
}

.prof-hero__stat em {
  font-size: 11px;
  font-style: normal;
  color: rgb(255 255 255 / 82%);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ---------- 模块标题 ---------- */
.prof-section-head {
  display: flex;
  gap: 16px;
  align-items: flex-end;
  justify-content: space-between;
  padding: 4px 4px 0;
}

.prof-section-head__eyebrow {
  font-size: 10px;
  font-weight: 800;
  color: #9a86e8;
  letter-spacing: 1.4px;
}

.prof-section-head h2 {
  margin: 3px 0 0;
  font-size: 20px;
  font-weight: 800;
  color: #251c4d;
}

.prof-section-head p {
  margin: 0;
  font-size: 12px;
  color: #8b85a3;
}

/* ---------- 通用卡片 ---------- */
.prof-card {
  padding: 20px 22px;
  background: rgb(255 255 255 / 94%);
  border: 1px solid #ece8fa;
  border-radius: 20px;
  box-shadow: 0 10px 28px rgb(74 46 160 / 6%);
}

.prof-card__head {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.prof-card__head h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 800;
  color: #2c2356;
}

.prof-card__head p {
  margin: 3px 0 0;
  font-size: 12px;
  color: #918ba8;
}

.prof-chip {
  display: inline-flex;
  flex: none;
  align-items: center;
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 700;
  color: #6b6488;
  background: #f4f2fb;
  border-radius: 999px;
}

.prof-chip--green {
  color: #047857;
  background: #e7f9f1;
}

.prof-chip--red {
  color: #be123c;
  background: #ffe9ee;
}

.prof-chip--purple {
  color: #5b3df5;
  background: #eeeaff;
}

.prof-empty-text {
  padding: 18px 0;
  font-size: 12px;
  color: #9a94b2;
  text-align: center;
}

/* ---------- 360° 布局 ---------- */
.prof-grid-360 {
  display: grid;
  grid-template-columns: minmax(0, 1.42fr) minmax(330px, 1fr);
  gap: 18px;
  align-items: start;
}

.prof-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.prof-legend {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #7a7593;
}

.prof-legend span {
  display: inline-flex;
  gap: 5px;
  align-items: center;
}

.prof-legend i {
  display: inline-block;
  width: 9px;
  height: 9px;
  border-radius: 50%;
}

.prof-radar-wrap {
  display: flex;
  justify-content: center;
  margin: -2px 0 4px;
}

.prof-radar-wrap :deep(.radar-chart__svg) {
  max-width: 440px;
}

.prof-radar-wrap :deep(.radar-chart__legend) {
  display: none;
}

.prof-dim-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 8px;
}

.prof-dim-tile {
  padding: 10px 12px;
  background: #faf9ff;
  border: 1px solid #eeeafb;
  border-radius: 14px;
  transition: all 0.18s ease;
}

.prof-dim-tile:hover {
  border-color: #cfc3fc;
  box-shadow: 0 6px 14px rgb(109 74 255 / 10%);
  transform: translateY(-1px);
}

.prof-dim-tile__top {
  display: flex;
  gap: 6px;
  align-items: center;
  justify-content: space-between;
}

.prof-dim-tile__top span {
  overflow: hidden;
  font-size: 12px;
  font-weight: 700;
  color: #3f3668;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.prof-dim-tile__top em {
  flex: none;
  padding: 1px 6px;
  font-size: 10px;
  font-style: normal;
  color: #6d4aff;
  background: #eeeaff;
  border-radius: 999px;
}

.prof-dim-tile__score {
  display: flex;
  gap: 5px;
  align-items: baseline;
  margin-top: 6px;
  white-space: nowrap;
}

.prof-dim-tile__score strong {
  font-size: 18px;
  font-weight: 800;
  color: #2c2356;
}

.prof-dim-tile__score span {
  overflow: hidden;
  font-size: 10px;
  color: #9a94b2;
  text-overflow: ellipsis;
}

.prof-dim-tile__score i {
  margin-left: auto;
  font-size: 11px;
  font-style: normal;
  font-weight: 700;
  color: #9a94b2;
}

.prof-dim-tile__score i.up {
  color: #059669;
}

.prof-dim-tile__score i.down {
  color: #e11d48;
}

.prof-dim-tile__bar {
  height: 5px;
  margin-top: 8px;
  overflow: hidden;
  background: #ebe6fd;
  border-radius: 999px;
}

.prof-dim-tile__bar span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #8b5cf6, #5b3df5);
  border-radius: inherit;
}

/* 综合指数 */
.prof-gauge {
  display: flex;
  gap: 16px;
  align-items: center;
}

.prof-gauge__ring {
  position: relative;
  flex: none;
  width: 132px;
  height: 132px;
}

.prof-gauge__ring svg {
  width: 100%;
  height: 100%;
}

.prof-gauge__track {
  fill: none;
  stroke: #efebfd;
  stroke-width: 12;
}

.prof-gauge__bar {
  fill: none;
  stroke: url(#profGaugeGrad);
  stroke-linecap: round;
  stroke-width: 12;
  transition: stroke-dashoffset 0.6s ease;
}

.prof-gauge__label {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.prof-gauge__label strong {
  font-size: 28px;
  font-weight: 800;
  line-height: 1;
  color: #2c2356;
}

.prof-gauge__label span {
  margin-top: 4px;
  font-size: 10px;
  color: #9a94b2;
}

.prof-gauge__meta {
  flex: 1;
  min-width: 0;
}

.prof-gauge__from {
  display: flex;
  gap: 6px;
  align-items: center;
  font-size: 12px;
  color: #6b6488;
}

.prof-gauge__from i {
  font-style: normal;
  color: #b6afd0;
}

.prof-level-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.prof-level-pills span {
  padding: 3px 8px;
  font-size: 11px;
  font-weight: 700;
  border-radius: 999px;
}

.prof-level-pills .is-advantage {
  color: #047857;
  background: #e7f9f1;
}

.prof-level-pills .is-steady {
  color: #4338ca;
  background: #eef0ff;
}

.prof-level-pills .is-growing {
  color: #b45309;
  background: #fff5e6;
}

.prof-level-pills .is-support {
  color: #be123c;
  background: #ffe9ee;
}

.prof-gauge__summary {
  margin: 10px 0 0;
  font-size: 12px;
  color: #8b85a3;
}

.prof-insights {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 11px 13px;
  margin: 14px 0 0;
  list-style: none;
  background: #f7f4ff;
  border-radius: 14px;
}

.prof-insights li {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  font-size: 12px;
  line-height: 1.55;
  color: #5b547a;
}

.prof-insights__dot {
  flex: none;
  width: 6px;
  height: 6px;
  margin-top: 6px;
  background: linear-gradient(135deg, #8b5cf6, #4f46e5);
  border-radius: 50%;
}

/* 进步最快 */
.prof-top-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.prof-top-item {
  display: flex;
  gap: 10px;
  align-items: center;
}

.prof-top-item__rank {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  font-size: 12px;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(145deg, #8b5cf6, #5b3df5);
  border-radius: 9px;
}

.prof-top-item__body {
  flex: 1;
  min-width: 0;
}

.prof-top-item__row {
  display: flex;
  gap: 6px;
  align-items: baseline;
  font-size: 12px;
}

.prof-top-item__row strong {
  color: #3f3668;
}

.prof-top-item__row span {
  color: #9a94b2;
}

.prof-top-item__row em {
  margin-left: auto;
  font-style: normal;
  font-weight: 800;
  color: #059669;
}

.prof-top-item__bar {
  height: 5px;
  margin-top: 6px;
  overflow: hidden;
  background: #f0edfc;
  border-radius: 999px;
}

.prof-top-item__bar span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #a78bfa, #6d4aff);
  border-radius: inherit;
}

/* 全维记录 */
.prof-record-card {
  padding: 14px;
}

.prof-records {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.prof-records > div {
  display: flex;
  flex-direction: column;
  gap: 1px;
  padding: 9px 10px;
  background: #faf9ff;
  border: 1px solid #f0edfb;
  border-radius: 12px;
}

.prof-records span {
  font-size: 11px;
  color: #9a94b2;
}

.prof-records strong {
  font-size: 18px;
  font-weight: 800;
  color: #362c66;
}

.prof-records i {
  margin-left: 2px;
  font-size: 10px;
  font-style: normal;
  font-weight: 600;
  color: #9a94b2;
}

/* ---------- 两列图表 ---------- */
.prof-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  align-items: stretch;
}

.prof-trend-badge {
  display: inline-flex;
  flex: none;
  gap: 6px;
  align-items: center;
  padding: 6px 11px;
  font-size: 12px;
  background: #f5f2ff;
  border-radius: 999px;
}

.prof-trend-badge span {
  color: #7a7593;
}

.prof-trend-badge i {
  font-style: normal;
  color: #b6afd0;
}

.prof-trend-badge strong {
  font-size: 15px;
  color: #4c2ee0;
}

.prof-trend-badge em {
  font-style: normal;
  font-weight: 800;
  color: #059669;
}

.prof-trend-badge em.down,
.prof-assess-node__body em.down {
  color: #e11d48;
}

.prof-mini-total {
  display: flex;
  flex: none;
  flex-direction: column;
  align-items: flex-end;
}

.prof-mini-total strong {
  font-size: 22px;
  font-weight: 800;
  line-height: 1;
  color: #d97706;
}

.prof-mini-total span {
  margin-top: 2px;
  font-size: 11px;
  color: #9a94b2;
}

.prof-chart-card :deep(.ctc) {
  margin-top: 4px;
}

.prof-chart-card :deep(.ctc__svg) {
  max-height: 248px;
}

.prof-assess-nodes {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 10px;
}

.prof-assess-node {
  display: flex;
  flex: 1;
  gap: 10px;
  align-items: flex-start;
  min-width: 180px;
  padding: 10px 12px;
  background: #faf9ff;
  border: 1px solid #eeeafb;
  border-radius: 14px;
}

.prof-assess-node__dot {
  flex: none;
  width: 9px;
  height: 9px;
  margin-top: 5px;
  background: linear-gradient(135deg, #a78bfa, #5b3df5);
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgb(109 74 255 / 12%);
}

.prof-assess-node__body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.prof-assess-node__body > span {
  font-size: 11px;
  color: #9a94b2;
}

.prof-assess-node__body strong {
  font-size: 16px;
  font-weight: 800;
  color: #33295f;
}

.prof-assess-node__body strong em {
  margin-left: 4px;
  font-size: 12px;
  font-style: normal;
  font-weight: 800;
  color: #059669;
}

.prof-assess-node__body small {
  font-size: 10px;
  color: #b0aac7;
}

.prof-train-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
  padding: 12px 0 10px;
  border-top: 1px solid #f1edfc;
}

.prof-train-summary > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 0 8px;
  border-right: 1px solid #f1edfc;
}

.prof-train-summary > div:last-child {
  border-right: none;
}

.prof-train-summary span {
  font-size: 11px;
  color: #9a94b2;
}

.prof-train-summary strong {
  font-size: 15px;
  font-weight: 800;
  color: #3a3068;
}

.prof-week-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.prof-week-pill {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 112px;
  padding: 8px 10px;
  background: #fffaf1;
  border: 1px solid #fbeccf;
  border-radius: 12px;
}

.prof-week-pill span {
  font-size: 11px;
  color: #b28a52;
}

.prof-week-pill strong {
  font-size: 12px;
  color: #7c5316;
}

/* ---------- 训练计划 ---------- */
.prof-grid-plan {
  display: grid;
  grid-template-columns: minmax(0, 1.42fr) minmax(320px, 1fr);
  gap: 18px;
  align-items: stretch;
}

.prof-plan-summary {
  padding: 10px 14px;
  margin-bottom: 12px;
  font-size: 13px;
  line-height: 1.6;
  color: #4a436a;
  background: #f7f4ff;
  border-left: 3px solid #8b5cf6;
  border-radius: 10px;
}

.prof-plan-meta {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.prof-plan-meta > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 9px 11px;
  background: #faf9ff;
  border: 1px solid #f0edfb;
  border-radius: 12px;
}

.prof-plan-meta span {
  font-size: 11px;
  color: #9a94b2;
}

.prof-plan-meta strong {
  font-size: 12px;
  font-weight: 700;
  color: #3a3068;
}

.prof-plan-meta em {
  display: block;
  margin-top: 1px;
  font-size: 10px;
  font-style: normal;
  font-weight: 500;
  color: #059669;
}

.prof-plan-progress {
  height: 8px;
  margin: 12px 0 14px;
  overflow: hidden;
  background: #efebfd;
  border-radius: 999px;
}

.prof-plan-progress span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #8b5cf6, #5b3df5);
  border-radius: inherit;
  transition: width 0.5s ease;
}

.prof-goals__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #4a436a;
}

.prof-goals__head em {
  font-style: normal;
  font-weight: 600;
  color: #059669;
}

.prof-goal {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #faf9ff;
  border: 1px solid #eeeafb;
  border-radius: 14px;
}

.prof-goal:last-child {
  margin-bottom: 0;
}

.prof-goal__icon {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  font-size: 12px;
  font-weight: 800;
  color: #6d4aff;
  background: #eeeaff;
  border-radius: 9px;
}

.prof-goal.is-done .prof-goal__icon {
  color: #047857;
  background: #d9f7e9;
}

.prof-goal.is-doing .prof-goal__icon {
  color: #b45309;
  background: #fff0d9;
}

.prof-goal.is-risk .prof-goal__icon {
  color: #be123c;
  background: #ffe4eb;
}

.prof-goal__body {
  flex: 1;
  min-width: 0;
}

.prof-goal__title {
  display: flex;
  gap: 8px;
  align-items: baseline;
  font-size: 13px;
  color: #3a3068;
}

.prof-goal__title strong {
  flex: none;
  font-size: 11px;
  color: #8b5cf6;
}

.prof-goal__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  margin-top: 5px;
  font-size: 11px;
  color: #9a94b2;
}

.prof-goal__dim {
  padding: 2px 8px;
  font-weight: 700;
  color: #5b3df5;
  background: #f1edff;
  border-radius: 999px;
}

.prof-goal__badge {
  padding: 2px 8px;
  font-weight: 700;
  color: #047857;
  background: #e7f9f1;
  border-radius: 999px;
}

.prof-goal.is-doing .prof-goal__badge {
  color: #b45309;
  background: #fff2df;
}

.prof-goal.is-idle .prof-goal__badge {
  color: #6b6488;
  background: #f1eff8;
}

.prof-goal.is-risk .prof-goal__badge {
  color: #be123c;
  background: #ffe7ed;
}

/* 近期训练 */
.prof-sessions {
  display: flex;
  flex-direction: column;
}

.prof-session {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 10px 2px;
  border-bottom: 1px dashed #ede9fa;
}

.prof-session:last-child {
  border-bottom: none;
}

.prof-session__icon {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  font-size: 13px;
  color: #fff;
  background: linear-gradient(145deg, #a78bfa, #6d4aff);
  border-radius: 11px;
  box-shadow: 0 6px 12px rgb(109 74 255 / 20%);
}

.prof-session__body {
  flex: 1;
  min-width: 0;
}

.prof-session__title {
  display: flex;
  gap: 8px;
  align-items: baseline;
  justify-content: space-between;
}

.prof-session__title strong {
  overflow: hidden;
  font-size: 13px;
  color: #3a3068;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.prof-session__title span {
  flex: none;
  font-size: 11px;
  color: #9a94b2;
}

.prof-session__meta {
  display: flex;
  gap: 8px;
  margin-top: 4px;
  font-size: 11px;
  color: #9a94b2;
}

.prof-session__ok {
  color: #059669;
  font-weight: 700;
}

/* ---------- 观察与时间轴 ---------- */
.prof-obs-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.prof-obs {
  padding: 11px 13px;
  background: #faf9ff;
  border: 1px solid #eeeafb;
  border-radius: 14px;
}

.prof-obs__head {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 5px;
}

.prof-obs__scene {
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 700;
  color: #4338ca;
  background: #eef0ff;
  border-radius: 999px;
}

.prof-obs__scene.scene-1 {
  color: #1d4ed8;
  background: #e4efff;
}

.prof-obs__scene.scene-2 {
  color: #5b3df5;
  background: #eeeaff;
}

.prof-obs__scene.scene-3 {
  color: #b45309;
  background: #fff2df;
}

.prof-obs__meta {
  font-size: 11px;
  color: #9a94b2;
}

.prof-obs p {
  margin: 0;
  font-size: 12px;
  line-height: 1.65;
  color: #50486f;
}

.prof-timeline {
  position: relative;
}

.prof-timeline__item {
  position: relative;
  display: flex;
  gap: 12px;
  padding-bottom: 12px;
}

.prof-timeline__item:last-child {
  padding-bottom: 0;
}

.prof-timeline__item:not(:last-child)::before {
  position: absolute;
  top: 30px;
  bottom: 2px;
  left: 15px;
  width: 1px;
  content: '';
  background: #e9e4f8;
}

.prof-timeline__icon {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 31px;
  height: 31px;
  font-size: 13px;
  background: #f1edff;
  border: 1px solid #e4dcff;
  border-radius: 10px;
}

.prof-timeline__icon.type-training {
  background: #fff7e8;
  border-color: #fbeccf;
}

.prof-timeline__icon.type-assessment {
  background: #eef0ff;
  border-color: #dfe3ff;
}

.prof-timeline__icon.type-report {
  background: #eaf8ff;
  border-color: #d5efff;
}

.prof-timeline__icon.type-review {
  background: #e9faf1;
  border-color: #cff2e1;
}

.prof-timeline__body {
  flex: 1;
  min-width: 0;
}

.prof-timeline__head {
  display: flex;
  gap: 8px;
  align-items: baseline;
  justify-content: space-between;
}

.prof-timeline__head strong {
  font-size: 13px;
  color: #3a3068;
}

.prof-timeline__head span {
  flex: none;
  font-size: 11px;
  color: #9a94b2;
}

.prof-timeline__body p {
  margin: 3px 0 0;
  font-size: 12px;
  line-height: 1.55;
  color: #7a7593;
}

/* 基础档案 tab */
.archive-panel {
  padding: 20px 22px;
}

@media (max-width: 1180px) {
  .prof-hero,
  .prof-grid-360,
  .prof-grid-plan,
  .prof-grid-2 {
    grid-template-columns: minmax(0, 1fr);
  }

  .prof-hero__stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .prof-hero {
    padding: 20px;
  }

  .prof-hero__profile {
    align-items: flex-start;
  }

  .prof-hero__stats,
  .prof-dim-grid,
  .prof-plan-meta,
  .prof-train-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .prof-records {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .prof-section-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .prof-tabs__hint {
    width: 100%;
    margin-left: 0;
  }

  .prof-gauge {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
