<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusReport, FocusReportExportResult } from '#/api/focus/report';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  message,
  Modal,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  exportFocusReportApi,
  generateFocusReportApi,
  getFocusReportDetailApi,
  invalidateFocusReportApi,
  signFocusReportApi,
  submitFocusReportApi,
  updateFocusReportDraftApi,
} from '#/api/focus/report';

import AssessmentRadarChart from '../assessment/components/AssessmentRadarChart.vue';

defineOptions({ name: 'FocusReportDetail' });

const REPORT_TYPE_LABELS: Record<string, string> = {
  '1': '阶段报告',
  '2': '结案报告',
  '3': '评估报告',
  '4': '家长版',
};
const REPORT_STATUS_LABELS: Record<string, string> = {
  '0': '草稿',
  '1': '待审核',
  '2': '已签发',
  '3': '已作废',
};
const REPORT_STATUS_TONES: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'amber',
  '2': 'green',
  '3': 'red',
};
const TREND_TONES: Record<string, BaseTone> = {
  下降: 'red',
  提高: 'green',
  持平: 'blue',
};
const SCENE_LABELS: Record<string, string> = {
  '1': '课堂',
  '2': '训练',
  '3': '家庭',
};
const DATA_SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '专业观察',
  '3': '模拟数据',
};

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
const accessCodes = computed(() => accessStore.accessCodes ?? []);
function hasPerm(code: string) {
  return (
    accessCodes.value.includes('*:*:*') || accessCodes.value.includes(code)
  );
}
const canEdit = computed(() => hasPerm('focus:report:edit'));
const canSubmit = computed(() => hasPerm('focus:report:submit'));
const canSign = computed(() => hasPerm('focus:report:sign'));
const canInvalidate = computed(() => hasPerm('focus:report:invalidate'));
const canGenerate = computed(() => hasPerm('focus:report:generate'));
const canExport = computed(() => hasPerm('focus:report:export'));

const reportId = computed(() => {
  const raw = route.query.id;
  return Array.isArray(raw) ? raw[0] : raw;
});
const loading = ref(true);
const report = ref<FocusReport | undefined>(undefined);
const snapshot = computed(() => report.value?.snapshot);
const dimensions = computed(() => snapshot.value?.dimensions ?? []);
const goals = computed(() => snapshot.value?.goalAchievement ?? []);
const observations = computed(() => snapshot.value?.observations?.items ?? []);

const baseAvgText = computed(
  () => `${fmtNumber(snapshot.value?.trendDetail?.baseAvgRatio, 1)}%`,
);
const currentAvgText = computed(
  () => `${fmtNumber(snapshot.value?.trendDetail?.currentAvgRatio, 1)}%`,
);

const radarLabels = computed(() =>
  dimensions.value.map(
    (dim) => dim.dimensionName || dim.dimensionCode || '维度',
  ),
);
const radarSeries = computed(() => [
  {
    color: '#94a3b8',
    name: '基线评估',
    values: dimensions.value.map((dim) => Number(dim.baseRatio ?? 0)),
  },
  {
    color: '#2563eb',
    name: '当前评估',
    values: dimensions.value.map((dim) => Number(dim.currentRatio ?? 0)),
  },
]);
const radarRawTexts = computed(() => [
  dimensions.value.map((dim) => `${Number(dim.baseRatio ?? 0).toFixed(1)}%`),
  dimensions.value.map((dim) => `${Number(dim.currentRatio ?? 0).toFixed(1)}%`),
]);

const dimensionColumns = [
  {
    dataIndex: 'dimensionName',
    key: 'dimensionName',
    title: '维度',
    width: 150,
  },
  { dataIndex: 'baseScore', key: 'baseScore', title: '基线得分', width: 100 },
  { dataIndex: 'baseRatio', key: 'baseRatio', title: '基线表现', width: 100 },
  {
    dataIndex: 'currentScore',
    key: 'currentScore',
    title: '当前得分',
    width: 100,
  },
  {
    dataIndex: 'currentRatio',
    key: 'currentRatio',
    title: '当前表现',
    width: 100,
  },
  { dataIndex: 'delta', key: 'delta', title: '变化（百分点）', width: 130 },
];
const goalColumns = [
  { dataIndex: 'goalNo', key: 'goalNo', title: '目标编号', width: 100 },
  { dataIndex: 'goalDesc', key: 'goalDesc', title: '目标描述', minWidth: 220 },
  {
    dataIndex: 'dimensionName',
    key: 'dimensionName',
    title: '维度',
    width: 110,
  },
  {
    dataIndex: 'baselineValue',
    key: 'baselineValue',
    title: '基线值',
    width: 100,
  },
  { dataIndex: 'targetValue', key: 'targetValue', title: '目标值', width: 100 },
  {
    dataIndex: 'achieveLabel',
    key: 'achieveLabel',
    title: '达成程度',
    width: 110,
  },
  { dataIndex: 'basis', key: 'basis', title: '评量依据', minWidth: 180 },
  {
    dataIndex: 'suggestion',
    key: 'suggestion',
    title: '调整建议',
    minWidth: 180,
  },
];

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-';
}
function fmtDate(value?: string) {
  return value ? String(value).slice(0, 10) : '-';
}
function fmtNumber(value?: number | string, digits = 2) {
  if (value === undefined || value === null || value === '') return '-';
  const num = Number(value);
  return Number.isNaN(num) ? '-' : num.toFixed(digits);
}
function fmtPercent(value?: number | string) {
  if (value === undefined || value === null || value === '') return '-';
  const num = Number(value);
  if (Number.isNaN(num)) return '-';
  const percent = num <= 1 ? num * 100 : num;
  return `${percent.toFixed(1)}%`;
}
function achieveTone(level?: null | string): BaseTone {
  if (level === '1') return 'green';
  if (level === '2') return 'blue';
  if (level === '3') return 'orange';
  if (level === '4') return 'purple';
  return 'blue';
}

async function loadReport() {
  if (!reportId.value) {
    message.error('缺少报告ID');
    await router.replace('/focus/report/index');
    return;
  }
  loading.value = true;
  try {
    report.value = await getFocusReportDetailApi(reportId.value);
  } catch (error: any) {
    message.error(error?.message || '报告不存在');
    await router.replace('/focus/report/index');
  } finally {
    loading.value = false;
  }
}

function backToList() {
  router.push('/focus/report/index');
}

/* ===== 编辑建议 ===== */
const editOpen = ref(false);
const editSubmitting = ref(false);
const editForm = reactive({ remark: '', suggestions: '' });

function openEdit() {
  if (!report.value || report.value.status !== '0') return;
  editForm.suggestions = report.value.suggestions ?? '';
  editForm.remark = report.value.remark ?? '';
  editOpen.value = true;
}

async function submitEdit() {
  if (!report.value) return;
  if (editForm.suggestions.trim().length > 2000) {
    message.warning('建议内容不超过 2000 字');
    return;
  }
  if (editForm.remark.trim().length > 500) {
    message.warning('备注不超过 500 字');
    return;
  }
  editSubmitting.value = true;
  try {
    report.value = await updateFocusReportDraftApi({
      id: report.value.id,
      suggestions: editForm.suggestions.trim(),
      remark: editForm.remark.trim() || undefined,
    });
    message.success('报告建议已保存（草稿）');
    editOpen.value = false;
  } finally {
    editSubmitting.value = false;
  }
}

/* ===== 提交 / 签发 ===== */
function openSubmit() {
  if (!report.value || report.value.status !== '0') return;
  const current = report.value;
  Modal.confirm({
    title: '提交审核',
    content: `确认将报告 ${current.reportNo} 提交审核？提交后将不能修改建议。`,
    okText: '确认提交',
    cancelText: '取消',
    async onOk() {
      report.value = await submitFocusReportApi(current.id);
      message.success('报告已提交审核');
    },
  });
}

function openSign() {
  if (!report.value || report.value.status !== '1') return;
  const current = report.value;
  Modal.confirm({
    title: '签发报告',
    content: `确认签发报告 ${current.reportNo}？签发后将写入电子签名与时间戳并封存快照，后续修改不影响已签发版本。`,
    okText: '确认签发',
    cancelText: '取消',
    async onOk() {
      report.value = await signFocusReportApi(current.id);
      message.success('报告已签发并封存快照');
    },
  });
}

/* ===== 作废 ===== */
const invalidOpen = ref(false);
const invalidSubmitting = ref(false);
const invalidReason = ref('');

function openInvalid() {
  if (!report.value || report.value.status !== '2') return;
  invalidReason.value = '';
  invalidOpen.value = true;
}

async function submitInvalid() {
  if (!report.value) return;
  const reason = invalidReason.value.trim();
  if (!reason) {
    message.warning('请填写作废原因');
    return;
  }
  if (reason.length > 500) {
    message.warning('作废原因不超过 500 字');
    return;
  }
  invalidSubmitting.value = true;
  try {
    report.value = await invalidateFocusReportApi(report.value.id, reason);
    message.success('报告已作废，原快照保持留痕');
    invalidOpen.value = false;
  } finally {
    invalidSubmitting.value = false;
  }
}

/* ===== 导出（标准版 / 家长版） ===== */
const exportOpen = ref(false);
const exportingMode = ref<'' | 'parent' | 'standard'>('');
const exportResult = ref<FocusReportExportResult | undefined>(undefined);

async function handleExport(mode: 'parent' | 'standard') {
  if (!report.value || report.value.status !== '2') return;
  const currentId = report.value.id;
  exportingMode.value = mode;
  try {
    const res = await exportFocusReportApi(currentId, mode);
    exportResult.value = res;
    exportOpen.value = true;
    message.success(
      `${res.modeLabel || (mode === 'parent' ? '家长版' : '标准版')} PDF 已生成`,
    );
    try {
      report.value = await getFocusReportDetailApi(currentId);
    } catch {
      // 刷新导出次数失败不影响已生成的下载链接
      if (report.value && res.exportCount !== undefined) {
        report.value = { ...report.value, exportCount: res.exportCount };
      }
    }
  } catch (error: any) {
    message.error(error?.message || '报告导出失败');
  } finally {
    exportingMode.value = '';
  }
}

/* ===== 更正 ===== */
const correctOpen = ref(false);
const correctSubmitting = ref(false);

function openCorrect() {
  if (!report.value || report.value.status !== '3') return;
  correctOpen.value = true;
}

async function submitCorrect() {
  if (!report.value) return;
  const current = report.value;
  correctSubmitting.value = true;
  try {
    const created = await generateFocusReportApi({
      childId: current.childId as number | string,
      planId: current.planId as number | string,
      reviewId: current.reviewId as number | string,
      periodStart: fmtDate(current.periodStart),
      periodEnd: fmtDate(current.periodEnd),
      reportType: current.reportType || '1',
      originReportId: current.id,
    });
    message.success('更正版报告已生成（草稿）');
    correctOpen.value = false;
    if (created?.id) {
      await router.replace({
        path: '/focus/report/detail',
        query: { id: String(created.id) },
      });
      await loadReport();
    } else {
      await loadReport();
    }
  } finally {
    correctSubmitting.value = false;
  }
}

onMounted(async () => {
  await loadReport();
});
</script>

<template>
  <div class="rp-detail">
    <div class="rp-head">
      <div class="rp-head__left">
        <Button class="rp-back" @click="backToList">返回列表</Button>
        <div>
          <h2 class="rp-title">
            {{ report?.reportNo || '报告详情' }}
            <BaseStatusTag
              v-if="report?.status"
              :text="REPORT_STATUS_LABELS[report.status] || report.status"
              :tone="REPORT_STATUS_TONES[report.status] ?? 'blue'"
            />
            <BaseStatusTag
              v-if="report?.trend"
              :text="`趋势：${report.trend}`"
              :tone="TREND_TONES[report.trend] ?? 'blue'"
            />
          </h2>
          <div class="rp-subtitle">
            {{ report?.childName || '-' }}
            <span v-if="report?.childNo">（{{ report.childNo }}）</span>
            ·
            {{
              REPORT_TYPE_LABELS[report?.reportType ?? ''] ||
              report?.reportType ||
              '-'
            }}
            · 周期 {{ fmtDate(report?.periodStart) }} ~
            {{ fmtDate(report?.periodEnd) }}
          </div>
        </div>
      </div>
      <div v-if="report" class="rp-head__actions">
        <Button v-if="canEdit && report.status === '0'" @click="openEdit">
          编辑建议
        </Button>
        <Button
          v-if="canSubmit && report.status === '0'"
          type="primary"
          @click="openSubmit"
        >
          提交审核
        </Button>
        <Button
          v-if="canSign && report.status === '1'"
          type="primary"
          @click="openSign"
        >
          签发报告
        </Button>
        <Button
          v-if="canExport && report.status === '2'"
          :disabled="exportingMode !== ''"
          :loading="exportingMode === 'standard'"
          @click="handleExport('standard')"
        >
          导出标准版
        </Button>
        <Button
          v-if="canExport && report.status === '2'"
          :disabled="exportingMode !== ''"
          :loading="exportingMode === 'parent'"
          @click="handleExport('parent')"
        >
          导出家长版
        </Button>
        <Button
          v-if="canInvalidate && report.status === '2'"
          danger
          @click="openInvalid"
        >
          作废报告
        </Button>
        <Button
          v-if="canGenerate && report.status === '3'"
          type="primary"
          @click="openCorrect"
        >
          生成更正版
        </Button>
      </div>
    </div>

    <div v-if="loading" class="rp-loading">正在加载报告…</div>

    <template v-else-if="report">
      <div v-if="report.invalidReason" class="rp-alert rp-alert--danger">
        本报告已作废，原因：{{
          report.invalidReason
        }}。原报告快照保持留痕，不可修改。
      </div>
      <div v-if="report.originReportNo" class="rp-alert rp-alert--info">
        本报告为更正版，更正自
        <Button
          size="small"
          type="link"
          @click="
            router.push({
              path: '/focus/report/detail',
              query: { id: String(report.originReportId) },
            })
          "
        >
          {{ report.originReportNo }}
        </Button>
      </div>

      <section class="rp-card">
        <h3>基本信息</h3>
        <Descriptions bordered :column="3" size="small">
          <DescriptionsItem label="报告编号">
            {{ report.reportNo || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="报告类型">
            {{
              REPORT_TYPE_LABELS[report.reportType ?? ''] ||
              report.reportType ||
              '-'
            }}
          </DescriptionsItem>
          <DescriptionsItem label="状态">
            <BaseStatusTag
              :text="
                REPORT_STATUS_LABELS[report.status ?? ''] ||
                report.status ||
                '-'
              "
              :tone="REPORT_STATUS_TONES[report.status ?? ''] ?? 'blue'"
            />
          </DescriptionsItem>
          <DescriptionsItem label="儿童">
            {{ report.childName || '-' }}
            <span v-if="report.childNo">（{{ report.childNo }}）</span>
          </DescriptionsItem>
          <DescriptionsItem label="个别化计划">
            {{ report.planNo || '-' }}
            <span v-if="report.planVersion"> · V{{ report.planVersion }}</span>
          </DescriptionsItem>
          <DescriptionsItem label="阶段评量">
            {{ report.reviewNo || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="报告周期">
            {{ fmtDate(report.periodStart) }} ~ {{ fmtDate(report.periodEnd) }}
          </DescriptionsItem>
          <DescriptionsItem label="引用评估 ID">
            {{ report.assessmentIds || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="导出次数">
            {{ report.exportCount ?? 0 }}
          </DescriptionsItem>
          <DescriptionsItem label="签发人">
            {{ report.signedByName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="签发时间">
            {{ fmtTime(report.signedAt) }}
          </DescriptionsItem>
          <DescriptionsItem label="更新时间">
            {{ fmtTime(report.updateTime) }}
          </DescriptionsItem>
        </Descriptions>
      </section>

      <template v-if="snapshot">
        <section class="rp-card">
          <h3>能力画像（基线 vs 当前）</h3>
          <div class="rp-profile">
            <div v-if="dimensions.length >= 2" class="rp-radar">
              <AssessmentRadarChart
                :labels="radarLabels"
                :raw-texts="radarRawTexts"
                :series="radarSeries"
              />
            </div>
            <div class="rp-profile__table">
              <Table
                :columns="dimensionColumns"
                :data-source="dimensions"
                :pagination="false"
                :row-key="(record: any) => record.dimensionCode"
                bordered
                size="small"
              >
                <template #bodyCell="{ column, record }">
                  <template v-if="column.key === 'baseRatio'">
                    {{ fmtNumber(record.baseRatio, 1) }}%
                  </template>
                  <template v-else-if="column.key === 'currentRatio'">
                    {{ fmtNumber(record.currentRatio, 1) }}%
                  </template>
                  <template v-else-if="column.key === 'delta'">
                    <span
                      :class="
                        Number(record.delta) > 0
                          ? 'rp-up'
                          : Number(record.delta) < 0
                            ? 'rp-down'
                            : ''
                      "
                    >
                      {{ Number(record.delta) > 0 ? '+' : ''
                      }}{{ fmtNumber(record.delta, 1) }}
                    </span>
                  </template>
                  <template v-else-if="column.key === 'dimensionName'">
                    {{ record.dimensionName || record.dimensionCode || '-' }}
                  </template>
                  <template v-else>
                    {{ fmtNumber(record[column.dataIndex as string], 2) }}
                  </template>
                </template>
              </Table>
              <div class="rp-sub">
                基线评估：{{
                  snapshot.assessments?.find((a) => a.role === 'base')
                    ?.assessmentNo || '-'
                }}
                · 当前评估：{{
                  snapshot.assessments?.find((a) => a.role === 'current')
                    ?.assessmentNo || '同基线'
                }}
              </div>
            </div>
          </div>
        </section>

        <section class="rp-card">
          <h3>目标达成逐项</h3>
          <Table
            :columns="goalColumns"
            :data-source="goals"
            :pagination="false"
            :row-key="(record: any) => record.goalId"
            bordered
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'achieveLabel'">
                <BaseStatusTag
                  :text="record.achieveLabel || '未评量'"
                  :tone="achieveTone(record.achieveLevel)"
                />
              </template>
              <template v-else-if="column.key === 'goalDesc'">
                {{ record.goalDesc || '-' }}
              </template>
              <template v-else-if="column.key === 'dimensionName'">
                {{ record.dimensionName || record.dimensionCode || '-' }}
              </template>
              <template v-else>
                {{ record[column.dataIndex as string] || '-' }}
              </template>
            </template>
          </Table>
        </section>

        <section class="rp-card">
          <h3>训练统计与周期观察</h3>
          <div class="rp-metrics">
            <div class="rp-metric">
              <span class="rp-metric__label">完成训练场次</span>
              <strong>{{ snapshot.training?.sessions ?? 0 }}</strong>
            </div>
            <div class="rp-metric">
              <span class="rp-metric__label">累计训练时长</span>
              <strong>{{ snapshot.training?.totalMinutes ?? 0 }} 分钟</strong>
            </div>
            <div class="rp-metric">
              <span class="rp-metric__label">出勤率</span>
              <strong>{{
                fmtPercent(snapshot.training?.attendanceRate)
              }}</strong>
            </div>
            <div class="rp-metric">
              <span class="rp-metric__label">周期观察记录</span>
              <strong>{{ snapshot.observations?.count ?? 0 }} 条</strong>
            </div>
          </div>
          <div v-if="observations.length > 0" class="rp-obs-list">
            <div
              v-for="obs in observations"
              :key="String(obs.id)"
              class="rp-obs-item"
            >
              <div class="rp-obs-item__head">
                <span>{{ fmtTime(obs.obsTime) }}</span>
                <BaseStatusTag
                  :text="SCENE_LABELS[obs.scene ?? ''] || obs.scene || '-'"
                  tone="blue"
                />
                <BaseStatusTag
                  :text="
                    DATA_SOURCE_LABELS[obs.dataSource ?? ''] ||
                    obs.dataSource ||
                    '-'
                  "
                  tone="purple"
                />
              </div>
              <div class="rp-obs-item__content">{{ obs.content }}</div>
            </div>
          </div>
          <div v-else class="rp-sub">周期内暂无观察记录</div>
        </section>

        <section class="rp-card">
          <h3>趋势与建议</h3>
          <div class="rp-trend">
            <div>
              <span class="rp-sub">基线平均表现</span>
              <strong>{{ baseAvgText }}</strong>
            </div>
            <div class="rp-trend__arrow">→</div>
            <div>
              <span class="rp-sub">当前平均表现</span>
              <strong>{{ currentAvgText }}</strong>
            </div>
            <BaseStatusTag
              :text="`趋势：${snapshot.trend || '-'}`"
              :tone="TREND_TONES[snapshot.trend ?? ''] ?? 'blue'"
            />
            <span class="rp-sub">
              变化 {{ Number(snapshot.trendDetail?.delta) > 0 ? '+' : ''
              }}{{ fmtNumber(snapshot.trendDetail?.delta, 1) }} 百分点（阈值 ±
              {{ snapshot.trendDetail?.threshold ?? 5 }}）
            </span>
          </div>
          <div class="rp-suggestions">
            {{ snapshot.suggestions || report.suggestions || '-' }}
          </div>
          <div v-if="report.remark" class="rp-sub">
            备注：{{ report.remark }}
          </div>
        </section>

        <section class="rp-card">
          <h3>来源标识与合规声明</h3>
          <div class="rp-legend">
            <span class="rp-sub">数据来源：</span>
            <BaseStatusTag
              v-for="item in snapshot.dataSourceLegend ?? []"
              :key="item"
              :text="item"
              tone="blue"
            />
            <span
              v-if="(snapshot.dataSourceLegend ?? []).length === 0"
              class="rp-sub"
            >
              -
            </span>
          </div>
          <div class="rp-disclaimer">
            <strong>合规声明：</strong>
            {{
              snapshot.disclaimer || '本评估为能力表现观察，不作为医学诊断依据'
            }}
          </div>
          <div v-if="snapshot.signature" class="rp-signature">
            <span>电子签名：{{ snapshot.signature.signedBy || '-' }}</span>
            <span>时间戳：{{ snapshot.signature.signedAt || '-' }}</span>
          </div>
          <div class="rp-sub">
            快照生成时间：{{ snapshot.generatedAt || '-' }}
          </div>
        </section>
      </template>

      <section v-else class="rp-card">
        <h3>报告内容</h3>
        <div class="rp-sub">暂无报告快照数据</div>
      </section>
    </template>

    <!-- 编辑建议 -->
    <Modal
      v-model:open="editOpen"
      :confirm-loading="editSubmitting"
      ok-text="保存草稿"
      title="编辑报告建议（草稿）"
      wrap-class-name="base-modal-md"
      @ok="submitEdit"
    >
      <Form layout="vertical">
        <FormItem label="建议内容（模板可编辑）" required>
          <Textarea
            v-model:value="editForm.suggestions"
            :maxlength="2000"
            :rows="8"
            placeholder="请填写报告建议"
            show-count
          />
        </FormItem>
        <FormItem label="备注">
          <Textarea
            v-model:value="editForm.remark"
            :maxlength="500"
            :rows="2"
            placeholder="可选"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 作废 -->
    <Modal
      v-model:open="invalidOpen"
      :confirm-loading="invalidSubmitting"
      ok-text="确认作废"
      title="作废报告"
      wrap-class-name="base-modal-md"
      @ok="submitInvalid"
    >
      <div class="rp-alert rp-alert--danger">
        确认作废报告
        {{ report?.reportNo }}？作废后快照保持原样留痕，需更正时可生成更正版。
      </div>
      <Form layout="vertical">
        <FormItem label="作废原因" required>
          <Textarea
            v-model:value="invalidReason"
            :maxlength="500"
            :rows="3"
            placeholder="请填写作废原因（必填）"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 导出结果 -->
    <Modal
      v-model:open="exportOpen"
      :footer="null"
      title="报告导出结果"
      wrap-class-name="base-modal-md"
    >
      <div class="rp-export">
        <div class="rp-alert rp-alert--info">
          {{
            exportResult?.modeLabel ||
            (exportResult?.mode === 'parent' ? '家长版' : '标准版')
          }}
          PDF 已生成，内嵌每页水印与合规声明；下载链接 15
          分钟内有效，请及时保存。
        </div>
        <Descriptions bordered :column="1" size="small">
          <DescriptionsItem label="导出版本">
            {{ exportResult?.modeLabel || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="文件名">
            {{ exportResult?.fileName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="水印">
            {{ exportResult?.watermark || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="链接有效期">
            {{ exportResult?.expireSeconds ?? 900 }} 秒
          </DescriptionsItem>
          <DescriptionsItem label="累计导出次数">
            {{ exportResult?.exportCount ?? report?.exportCount ?? 0 }}
          </DescriptionsItem>
        </Descriptions>
        <div class="rp-export__actions">
          <Button
            v-if="exportResult?.url"
            :href="exportResult.url"
            rel="noopener"
            target="_blank"
            type="primary"
          >
            下载 PDF
          </Button>
          <Button @click="exportOpen = false">关闭</Button>
        </div>
        <div class="rp-sub">
          导出动作已写入审计日志（module=report, action=export）。
        </div>
      </div>
    </Modal>

    <!-- 更正 -->
    <Modal
      v-model:open="correctOpen"
      :confirm-loading="correctSubmitting"
      ok-text="生成更正版"
      title="生成更正版报告"
      wrap-class-name="base-modal-md"
      @ok="submitCorrect"
    >
      <div class="rp-alert rp-alert--info">
        将基于原报告
        {{ report?.reportNo }}
        的儿童、计划、阶段评量与周期重新汇总快照，生成更正版草稿（编号追加 -C1 /
        -C2 …），原报告保持留痕。
      </div>
      <Descriptions bordered :column="1" size="small">
        <DescriptionsItem label="儿童">
          {{ report?.childName || '-' }}
        </DescriptionsItem>
        <DescriptionsItem label="报告周期">
          {{ fmtDate(report?.periodStart) }} ~ {{ fmtDate(report?.periodEnd) }}
        </DescriptionsItem>
        <DescriptionsItem label="阶段评量">
          {{ report?.reviewNo || '-' }}
        </DescriptionsItem>
      </Descriptions>
    </Modal>
  </div>
</template>

<style scoped>
.rp-export {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rp-export__actions {
  display: flex;
  gap: 8px;
}

.rp-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 4px 0 24px;
}

.rp-head {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 16px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 2px rgb(15 23 42 / 6%);
}

.rp-head__left {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.rp-head__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.rp-title {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.rp-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: #64748b;
}

.rp-loading {
  padding: 48px;
  color: #64748b;
  text-align: center;
  background: #fff;
  border-radius: 12px;
}

.rp-card {
  padding: 16px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 2px rgb(15 23 42 / 6%);
}

.rp-card h3 {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
}

.rp-alert {
  padding: 10px 14px;
  font-size: 13px;
  line-height: 1.6;
  border-radius: 8px;
}

.rp-alert--danger {
  margin-bottom: 12px;
  color: #991b1b;
  background: #fef2f2;
}

.rp-alert--info {
  margin-bottom: 12px;
  color: #1e40af;
  background: #eff6ff;
}

.rp-profile {
  display: grid;
  grid-template-columns: minmax(280px, 420px) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.rp-radar {
  padding: 8px;
  background: #f8fafc;
  border-radius: 10px;
}

.rp-profile__table {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
  overflow-x: auto;
}

.rp-sub {
  font-size: 12px;
  color: #64748b;
}

.rp-up {
  font-weight: 600;
  color: #059669;
}

.rp-down {
  font-weight: 600;
  color: #dc2626;
}

.rp-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.rp-metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  background: #f8fafc;
  border-radius: 10px;
}

.rp-metric__label {
  font-size: 12px;
  color: #64748b;
}

.rp-metric strong {
  font-size: 20px;
  color: #0f172a;
}

.rp-obs-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.rp-obs-item {
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.rp-obs-item__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #64748b;
}

.rp-obs-item__content {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.6;
  color: #1e293b;
}

.rp-trend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  padding: 12px;
  margin-bottom: 12px;
  background: #f8fafc;
  border-radius: 10px;
}

.rp-trend > div:not(.rp-trend__arrow) {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.rp-trend strong {
  font-size: 18px;
  color: #0f172a;
}

.rp-trend__arrow {
  font-size: 18px;
  color: #94a3b8;
}

.rp-suggestions {
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.8;
  color: #1e293b;
  white-space: pre-wrap;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
}

.rp-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-bottom: 10px;
}

.rp-disclaimer {
  padding: 10px 12px;
  font-size: 13px;
  color: #7c2d12;
  background: #fff7ed;
  border-radius: 8px;
}

.rp-signature {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin: 10px 0 6px;
  font-size: 13px;
  color: #0f172a;
}

@media (width <= 1100px) {
  .rp-profile {
    grid-template-columns: 1fr;
  }

  .rp-metrics {
    grid-template-columns: repeat(2, 1fr);
  }

  .rp-head {
    flex-direction: column;
  }
}
</style>
