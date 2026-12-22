<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusChild } from '#/api/focus/child';
import type {
  FocusSession,
  FocusTrainingPeriodSummary,
} from '#/api/focus/session';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Descriptions,
  DescriptionsItem,
  Input,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  correctFocusSessionApi,
  getFocusSessionDetailApi,
  getFocusSessionListApi,
  getFocusTrainingPeriodSummaryApi,
} from '#/api/focus/session';

defineOptions({ name: 'FocusSessionList' });

const STATUS_OPTIONS = [
  { label: '进行中', value: '0' },
  { label: '完成', value: '1' },
  { label: '中止', value: '2' },
];
const STATUS_LABELS: Record<string, string> = {
  '0': '进行中',
  '1': '完成',
  '2': '中止',
};
const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'green',
  '2': 'orange',
};
const SOURCE_OPTIONS = [
  { label: '设备采集', value: '1' },
  { label: '治疗师旁记', value: '2' },
];
const SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '治疗师旁记',
};
const DATA_SOURCE_LABELS: Record<string, string> = {
  '1': '设备采集',
  '2': '专业观察',
  '3': '模拟数据',
};
const GOAL_STATUS_LABELS: Record<string, string> = {
  '1': '未开始',
  '2': '进行中',
  '3': '已达成',
  '4': '未达成',
  '5': '已调整',
  '6': '已取消',
};
const ACHIEVE_LABELS: Record<string, string> = {
  '1': '达成',
  '2': '部分达成',
  '3': '未达成',
  '4': '不再适用',
};

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canCorrect = computed(() => hasPerm('focus:session:correct'));

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const children = ref<FocusChild[]>([]);
const childOptions = computed(() =>
  children.value.map((child) => ({
    label: `${child.name ?? '未命名'}${child.childNo ? ` · ${child.childNo}` : ''}`,
    value: String(child.id),
  })),
);

function reloadTable() {
  const gridApi = (tablePageRef.value as any)?.gridApi;
  gridApi?.query?.();
}

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-';
}

function fmtDate(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 10) : '-';
}

function fmtClock(value?: string) {
  return value ? value.replace('T', ' ').slice(11, 19) : '-';
}

function durationText(sec?: number) {
  if (sec === null || sec === undefined) {
    return '-';
  }
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return m > 0 ? `${m} 分 ${s} 秒` : `${s} 秒`;
}

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '场次ID / 设备' },
      fieldName: 'keyword',
      label: '关键字',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: childOptions.value,
        optionFilterProp: 'label',
        placeholder: '全部儿童',
        showSearch: true,
      },
      fieldName: 'childId',
      label: '儿童',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部状态',
      },
      fieldName: 'status',
      label: '状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: SOURCE_OPTIONS,
        placeholder: '全部来源',
      },
      fieldName: 'source',
      label: '来源',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'dateRange',
      label: '训练日期',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'sessionId', slots: { default: 'sessionId' }, title: '场次ID', width: 138 },
    { field: 'childName', slots: { default: 'child' }, title: '儿童 / 计划', width: 108 },
    { field: 'planItemNo', slots: { default: 'content' }, title: '训练内容', minWidth: 155 },
    { field: 'levelName', slots: { default: 'level' }, title: '关卡', width: 92 },
    { field: 'startTime', slots: { default: 'time' }, title: '开始 / 结束', width: 135 },
    { field: 'durationSec', slots: { default: 'duration' }, title: '时长', width: 76 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 70 },
    { field: 'source', slots: { default: 'source' }, title: '来源', width: 82 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 130 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, values) =>
        await getFocusSessionListApi(page, values ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

async function loadChildren() {
  try {
    const res = await getFocusChildListApi(
      { currentPage: 1, pageSize: 200 },
      {},
    );
    children.value = res.items ?? [];
  } catch {
    children.value = [];
  }
}

/* ===== 周 / 月聚合 ===== */
function todayStr() {
  const d = new Date();
  const m = `${d.getMonth() + 1}`.padStart(2, '0');
  const day = `${d.getDate()}`.padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
}

const summaryChildId = ref<string | undefined>(undefined);
const summaryPeriod = ref<'month' | 'week'>('week');
const summaryAnchor = ref<string>(todayStr());
const summaryLoading = ref(false);
const summary = ref<FocusTrainingPeriodSummary | undefined>(undefined);

async function loadPeriodSummary() {
  if (!summaryChildId.value) {
    message.warning('请先选择需要查看聚合的儿童');
    return;
  }
  summaryLoading.value = true;
  try {
    summary.value = await getFocusTrainingPeriodSummaryApi(
      summaryChildId.value,
      summaryPeriod.value,
      summaryAnchor.value || undefined,
    );
  } finally {
    summaryLoading.value = false;
  }
}

function ratioPercent(ratio?: number | string) {
  return `${(Number(ratio ?? 0) * 100).toFixed(1)}%`;
}

function attendancePercent(value?: number | string) {
  return `${(Number(value ?? 0) * 100).toFixed(1)}%`;
}

/* ===== 详情 ===== */
const detailOpen = ref(false);
const detailLoading = ref(false);
const detail = ref<FocusSession | undefined>(undefined);

async function openDetail(row: FocusSession) {
  detail.value = row;
  detailOpen.value = true;
  detailLoading.value = true;
  try {
    detail.value = (await getFocusSessionDetailApi(row.id)) ?? row;
  } finally {
    detailLoading.value = false;
  }
}

function prettyJson(value: unknown) {
  if (value === null || value === undefined) {
    return '{}';
  }
  try {
    return JSON.stringify(value, null, 2);
  } catch {
    return String(value);
  }
}

/* ===== 更正申请 ===== */
const correctOpen = ref(false);
const correctSubmitting = ref(false);
const correctTarget = ref<FocusSession | undefined>(undefined);
const correctForm = reactive({ metricsText: '', reason: '' });

function openCorrect(row: FocusSession) {
  if (!canCorrect.value) {
    return;
  }
  if (row.status === '0') {
    message.warning('进行中的训练场次不可更正，请先完成或中止');
    return;
  }
  correctTarget.value = row;
  correctForm.reason = '';
  correctForm.metricsText = prettyJson(row.metrics ?? {});
  correctOpen.value = true;
}

async function submitCorrect() {
  if (!correctTarget.value) {
    return;
  }
  const reason = correctForm.reason.trim();
  if (!reason) {
    message.warning('请填写更正原因');
    return;
  }
  if (reason.length > 200) {
    message.warning('更正原因不超过 200 字');
    return;
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(correctForm.metricsText);
  } catch {
    message.warning('更正后指标须为合法 JSON 对象');
    return;
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    message.warning('更正后指标须为 JSON 对象');
    return;
  }
  if (Object.keys(parsed as Record<string, unknown>).length === 0) {
    message.warning('更正后的指标不能为空');
    return;
  }
  correctSubmitting.value = true;
  try {
    const updated = await correctFocusSessionApi(correctTarget.value.id, {
      correctedMetrics: parsed as Record<string, any>,
      reason,
    });
    message.success('更正申请已留痕，原始场次指标未被覆盖');
    correctOpen.value = false;
    reloadTable();
    if (detailOpen.value && detail.value?.id === correctTarget.value.id) {
      detail.value =
        updated ?? (await getFocusSessionDetailApi(correctTarget.value.id));
    }
  } finally {
    correctSubmitting.value = false;
  }
}

onMounted(async () => {
  await loadChildren();
});
</script>

<template>
  <BasePage>
    <div class="ss-summary-panel">
      <div class="ss-summary-toolbar">
        <div class="ss-summary-toolbar__title">
          <span class="font-medium">周 / 月训练聚合</span>
          <span class="ss-sub">
            自动汇总训练次数、累计时长、出勤率、维度占比与目标进度
          </span>
        </div>
        <div class="ss-summary-toolbar__controls">
          <Select
            v-model:value="summaryChildId"
            :options="childOptions"
            class="ss-control-child"
            option-filter-prop="label"
            placeholder="选择儿童"
            show-search
          />
          <Select
            v-model:value="summaryPeriod"
            :options="[
              { label: '周报（周一至周日）', value: 'week' },
              { label: '月报（自然月）', value: 'month' },
            ]"
            class="ss-control-period"
          />
          <DatePicker
            v-model:value="summaryAnchor"
            class="ss-control-date"
            placeholder="锚点日期"
            value-format="YYYY-MM-DD"
          />
          <Button
            :loading="summaryLoading"
            type="primary"
            @click="loadPeriodSummary"
          >
            生成聚合
          </Button>
        </div>
      </div>

      <div v-if="summary" class="ss-summary-body">
        <div class="ss-summary-head">
          <span class="font-medium">
            {{ summary.childName || '儿童' }} ·
            {{ summary.periodType === 'month' ? '月报' : '周报' }}
          </span>
          <span class="ss-sub">
            {{ summary.from || '-' }} ~ {{ summary.to || '-' }}
          </span>
        </div>
        <div class="ss-stats">
          <div class="ss-stat">
            <span class="ss-stat__label">完成训练次数</span>
            <span class="ss-stat__value">{{ summary.sessionCount ?? 0 }}</span>
          </div>
          <div class="ss-stat">
            <span class="ss-stat__label">累计训练时长</span>
            <span class="ss-stat__value">
              {{ summary.totalMinutes ?? 0 }} 分钟
            </span>
          </div>
          <div class="ss-stat">
            <span class="ss-stat__label">出勤率</span>
            <span class="ss-stat__value">
              {{ attendancePercent(summary.attendanceRate) }}
            </span>
            <span class="ss-stat__sub">
              到场 {{ summary.attendedCount ?? 0 }} / 已点名
              {{ summary.checkedCount ?? 0 }}（排课
              {{ summary.scheduleCount ?? 0 }}）
            </span>
          </div>
          <div class="ss-stat">
            <span class="ss-stat__label">训练维度数</span>
            <span class="ss-stat__value">
              {{ summary.dimensionShares?.length ?? 0 }}
            </span>
          </div>
        </div>

        <div class="ss-block">
          <div class="ss-block__title">各维度训练时长占比</div>
          <div
            v-if="(summary.dimensionShares ?? []).length === 0"
            class="ss-empty"
          >
            周期内暂无完成训练记录
          </div>
          <div
            v-for="item in summary.dimensionShares ?? []"
            :key="item.dimensionCode"
            class="ss-dim-row"
          >
            <span class="ss-dim-name">{{ item.dimensionName || '-' }}</span>
            <div class="ss-dim-bar">
              <div
                class="ss-dim-bar__fill"
                :style="{ width: `${Number(item.ratio ?? 0) * 100}%` }"
              ></div>
            </div>
            <span class="ss-dim-meta">
              {{ item.durationMinutes ?? 0 }} 分钟 ·
              {{ item.sessionCount ?? 0 }} 次 · {{ ratioPercent(item.ratio) }}
            </span>
          </div>
        </div>

        <div class="ss-block">
          <div class="ss-block__title">目标进度</div>
          <div
            v-if="(summary.goalProgress ?? []).length === 0"
            class="ss-empty"
          >
            当前没有生效计划中的短期目标
          </div>
          <div v-else class="ss-goal-table">
            <div class="ss-goal-row ss-goal-row--head">
              <span>目标</span>
              <span>维度</span>
              <span>状态</span>
              <span>周期训练</span>
              <span>最近评量达成</span>
            </div>
            <div
              v-for="goal in summary.goalProgress ?? []"
              :key="String(goal.goalId)"
              class="ss-goal-row"
            >
              <span class="ss-goal-desc">
                {{ goal.goalNo ? `${goal.goalNo} · ` : ''
                }}{{ goal.goalDesc || '-' }}
              </span>
              <span>{{ goal.dimensionName || '-' }}</span>
              <BaseStatusTag
                :text="
                  GOAL_STATUS_LABELS[goal.goalStatus ?? ''] ||
                  goal.goalStatus ||
                  '-'
                "
                tone="purple"
              />
              <span>
                {{ goal.sessionCount ?? 0 }} 次 /
                {{ goal.totalMinutes ?? 0 }} 分钟
              </span>
              <span>
                <template v-if="goal.latestAchieveLevel">
                  {{
                    ACHIEVE_LABELS[goal.latestAchieveLevel] ||
                    goal.latestAchieveLevel
                  }}
                  <span class="ss-sub">
                    （{{ goal.latestReviewDate || '-' }}）
                  </span>
                </template>
                <template v-else>-</template>
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <BaseSearchTablePage
      ref="tablePageRef"
      :form-options="formOptions"
      :grid-options="gridOptions"
    >
      <template #sessionId="{ row }">
        <Button
          class="ss-link"
          size="small"
          type="link"
          @click="openDetail(row)"
        >
          {{ row.sessionId || '-' }}
        </Button>
      </template>
      <template #child="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">{{ row.childName || '-' }}</span>
          <span class="ss-cell__sub">{{ row.planNo || '-' }}</span>
        </div>
      </template>
      <template #content="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">
            {{
              row.goalId && Number(row.goalId) > 0
                ? row.goalDesc || '短期目标'
                : row.activityDesc || '非目标活动'
            }}
          </span>
          <span class="ss-cell__sub">{{ row.planItemNo || '-' }}</span>
        </div>
      </template>
      <template #level="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">{{ row.levelName || '-' }}</span>
          <span class="ss-cell__sub">{{ row.levelCode || '' }}</span>
        </div>
      </template>
      <template #time="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">{{ fmtDate(row.startTime) }}</span>
          <span class="ss-cell__sub ss-cell__time">
            {{ fmtClock(row.startTime) }}–{{ fmtClock(row.endTime) }}
          </span>
        </div>
      </template>
      <template #duration="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">
            {{ durationText(row.durationSec) }}
          </span>
          <BaseStatusTag
            v-if="row.durationExceeded === '1'"
            text="超时截断"
            tone="amber"
          />
        </div>
      </template>
      <template #status="{ row }">
        <BaseStatusTag
          :text="STATUS_LABELS[row.status ?? ''] || row.status || '-'"
          :tone="STATUS_TONES[row.status ?? ''] ?? 'blue'"
        />
      </template>
      <template #source="{ row }">
        <div class="ss-cell">
          <span class="ss-cell__title">
            {{ SOURCE_LABELS[row.source ?? ''] || row.source || '-' }}
          </span>
          <BaseStatusTag
            v-if="row.offlineFlag === '1'"
            text="离线补传"
            tone="teal"
          />
        </div>
      </template>
      <template #action="{ row }">
        <Button size="small" type="link" @click="openDetail(row)">
          查看详情
        </Button>
        <Button
          v-if="canCorrect && row.status !== '0'"
          size="small"
          type="link"
          @click="openCorrect(row)"
        >
          更正申请
        </Button>
      </template>
    </BaseSearchTablePage>
  </BasePage>

  <Modal
    v-model:open="detailOpen"
    :footer="null"
    title="训练场次详情"
    width="820px"
  >
    <Descriptions bordered :column="2" :loading="detailLoading" size="small">
      <DescriptionsItem label="场次ID" :span="2">
        {{ detail?.sessionId || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="儿童">
        {{ detail?.childName || '-' }}
        <span v-if="detail?.childNo" class="ss-sub">
          （{{ detail.childNo }}）
        </span>
      </DescriptionsItem>
      <DescriptionsItem label="状态">
        <BaseStatusTag
          :text="STATUS_LABELS[detail?.status ?? ''] || detail?.status || '-'"
          :tone="STATUS_TONES[detail?.status ?? ''] ?? 'blue'"
        />
      </DescriptionsItem>
      <DescriptionsItem label="所属计划">
        {{ detail?.planNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="计划项">
        {{ detail?.planItemNo || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="目标 / 活动" :span="2">
        {{
          detail?.goalId && Number(detail.goalId) > 0
            ? detail?.goalDesc || '短期目标'
            : detail?.activityDesc || '非目标活动'
        }}
      </DescriptionsItem>
      <DescriptionsItem label="关卡">
        {{ detail?.levelName || '-' }}
        <span v-if="detail?.levelCode" class="ss-sub">
          （{{ detail.levelCode }}）
        </span>
      </DescriptionsItem>
      <DescriptionsItem label="时长">
        {{ durationText(detail?.durationSec) }}
        <BaseStatusTag
          v-if="detail?.durationExceeded === '1'"
          class="ml-2"
          text="超时截断"
          tone="amber"
        />
      </DescriptionsItem>
      <DescriptionsItem label="开始时间">
        {{ fmtTime(detail?.startTime) }}
      </DescriptionsItem>
      <DescriptionsItem label="结束时间">
        {{ fmtTime(detail?.endTime) }}
      </DescriptionsItem>
      <DescriptionsItem label="来源">
        {{ SOURCE_LABELS[detail?.source ?? ''] || detail?.source || '-' }}
        <BaseStatusTag
          v-if="detail?.offlineFlag === '1'"
          class="ml-2"
          text="离线补传"
          tone="teal"
        />
      </DescriptionsItem>
      <DescriptionsItem label="数据来源">
        {{
          DATA_SOURCE_LABELS[detail?.dataSource ?? ''] ||
          detail?.dataSource ||
          '-'
        }}
      </DescriptionsItem>
      <DescriptionsItem label="操作人">
        {{ detail?.operatorName || '-' }}
      </DescriptionsItem>
      <DescriptionsItem label="设备标识">
        {{ detail?.deviceId || '-' }}
      </DescriptionsItem>
      <DescriptionsItem v-if="detail?.abortReason" label="中止原因" :span="2">
        {{ detail.abortReason }}
      </DescriptionsItem>
      <DescriptionsItem v-if="detail?.remark" label="备注" :span="2">
        {{ detail.remark }}
      </DescriptionsItem>
      <DescriptionsItem label="采集指标" :span="2">
        <pre class="ss-json">{{ prettyJson(detail?.metrics) }}</pre>
      </DescriptionsItem>
      <DescriptionsItem label="更正留痕" :span="2">
        <div v-if="(detail?.corrections ?? []).length === 0" class="ss-sub">
          暂无更正申请
        </div>
        <div
          v-for="item in detail?.corrections ?? []"
          :key="String(item.auditId)"
          class="ss-correction"
        >
          <div>
            <span class="font-medium">{{ item.operatorName || '操作人' }}</span>
            <span class="ss-sub"> · {{ fmtTime(item.opTime) }}</span>
          </div>
          <div>原因：{{ item.reason || '-' }}</div>
          <pre class="ss-json">{{ prettyJson(item.correctedMetrics) }}</pre>
        </div>
      </DescriptionsItem>
    </Descriptions>
  </Modal>

  <Modal
    v-model:open="correctOpen"
    :confirm-loading="correctSubmitting"
    ok-text="提交更正申请"
    title="更正申请（只留痕，不覆盖原值）"
    width="640px"
    @ok="submitCorrect"
  >
    <div class="ss-form">
      <div class="ss-form__label">更正原因（必填，≤200 字）</div>
      <Input
        v-model:value="correctForm.reason"
        :maxlength="200"
        placeholder="如：现场核对发现正确率录入有误"
        show-count
      />
      <div class="ss-form__label">更正后的指标（JSON 对象）</div>
      <Textarea
        v-model:value="correctForm.metricsText"
        :rows="8"
        class="ss-mono"
        placeholder="请输入 JSON 对象，如 completion / accuracy / rounds"
      />
      <div class="ss-sub">
        提交后原场次指标保持不变，更正原因与更正指标写入审计留痕，详情「更正留痕」可回看。
      </div>
    </div>
  </Modal>
</template>

<style scoped>
.ss-summary-panel {
  padding: 14px 16px;
  margin-bottom: 12px;
  background: var(--base-neutral-50);
  border: 1px solid var(--base-line);
  border-radius: 10px;
}

.ss-summary-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}

.ss-summary-toolbar__title {
  display: flex;
  gap: 8px;
  align-items: baseline;
}

.ss-summary-toolbar__controls {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.ss-control-child {
  width: 200px;
}

.ss-control-period {
  width: 185px;
}

.ss-control-date {
  width: 150px;
}

.ss-sub {
  font-size: 12px;
  color: var(--base-muted);
}

.ss-summary-body {
  padding-top: 12px;
  margin-top: 12px;
  border-top: 1px dashed var(--base-line);
}

.ss-summary-head {
  display: flex;
  gap: 10px;
  align-items: baseline;
  margin-bottom: 10px;
}

.ss-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.ss-stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  background: var(--base-neutral-50);
  border-radius: 8px;
}

.ss-stat__label {
  font-size: 12px;
  color: var(--base-muted);
}

.ss-stat__value {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.ss-stat__sub {
  font-size: 12px;
  color: var(--base-muted);
}

.ss-block {
  margin-top: 12px;
}

.ss-block__title {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 600;
}

.ss-empty {
  padding: 8px 0;
  font-size: 12px;
  color: var(--base-muted);
}

.ss-dim-row {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 4px 0;
}

.ss-dim-name {
  flex: 0 0 120px;
  font-size: 13px;
}

.ss-dim-bar {
  flex: 1 1 auto;
  height: 8px;
  overflow: hidden;
  background: var(--base-neutral-50);
  border-radius: 4px;
}

.ss-dim-bar__fill {
  height: 100%;
  background: var(--base-primary);
  border-radius: 4px;
}

.ss-dim-meta {
  flex: 0 0 200px;
  font-size: 12px;
  color: var(--base-muted);
  text-align: right;
}

.ss-goal-table {
  overflow-x: auto;
  border: 1px solid var(--base-line);
  border-radius: 8px;
}

.ss-goal-row {
  display: grid;
  grid-template-columns: 2.2fr 0.8fr 0.8fr 1fr 1.2fr;
  gap: 8px;
  align-items: center;
  padding: 8px 10px;
  font-size: 13px;
  border-bottom: 1px solid var(--base-line);
}

.ss-goal-row:last-child {
  border-bottom: none;
}

.ss-goal-row--head {
  font-weight: 600;
  color: var(--base-ink-2);
  background: var(--base-neutral-50);
}

.ss-goal-desc {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ss-link {
  display: block;
  width: 100%;
  padding: 0;
  overflow: hidden;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ss-link :deep(span) {
  display: inline;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ss-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: flex-start;
  min-width: 0;
  max-width: 100%;
}

.ss-cell__title {
  font-size: 13px;
  line-height: 1.4;
  color: var(--base-ink);
  overflow-wrap: anywhere;
}

.ss-cell__sub {
  font-size: 12px;
  line-height: 1.35;
  color: var(--base-muted);
}

.ss-cell__time {
  font-size: 11px;
  white-space: nowrap;
}

.ss-json {
  max-height: 180px;
  padding: 8px;
  margin: 0;
  overflow: auto;
  font-size: 12px;
  background: var(--base-neutral-50);
  border-radius: 6px;
}

.ss-correction {
  padding: 6px 0;
  border-bottom: 1px dashed var(--base-line);
}

.ss-correction:last-child {
  border-bottom: none;
}

.ss-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ss-form__label {
  margin-top: 6px;
  font-size: 13px;
  font-weight: 500;
}

.ss-mono {
  font-family: monospace;
}
</style>
