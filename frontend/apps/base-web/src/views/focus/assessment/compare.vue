<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusAssessment,
  FocusAssessmentCompare,
  FocusAssessmentCompareDimension,
  FocusAssessmentCompareSide,
} from '#/api/focus/assessment';
import type { FocusChild } from '#/api/focus/child';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import { Alert, Button, message, Select, Spin, Table } from 'ant-design-vue';

import {
  compareFocusAssessmentApi,
  getFocusAssessmentListApi,
} from '#/api/focus/assessment';
import { getFocusChildListApi } from '#/api/focus/child';

import AssessmentRadarChart from './components/AssessmentRadarChart.vue';

defineOptions({ name: 'FocusAssessmentCompare' });

const ASSESS_TYPE_LABELS: Record<string, string> = {
  '1': '基线评估',
  '2': '阶段评估',
  '3': '复评',
};
const BASE_COLOR = '#2563eb';
const TARGET_COLOR = '#059669';

const route = useRoute();
const router = useRouter();

const children = ref<FocusChild[]>([]);
const selectedChildId = ref<string>();
const completedList = ref<FocusAssessment[]>([]);
const baseId = ref<string>();
const targetId = ref<string>();
const listLoading = ref(false);
const comparing = ref(false);
const result = ref<FocusAssessmentCompare>();

function queryString(value: unknown) {
  if (Array.isArray(value)) {
    return value[0] === undefined || value[0] === null ? '' : String(value[0]);
  }
  return value === undefined || value === null ? '' : String(value);
}

function typeText(value?: string) {
  return ASSESS_TYPE_LABELS[value ?? ''] ?? value ?? '-';
}
function displayValue(value?: null | number | string) {
  if (value === undefined || value === null || value === '') return '-';
  return String(value);
}
function trendTone(trend?: string): BaseTone {
  if (trend === '提高') return 'green';
  if (trend === '下降') return 'red';
  if (trend === '持平') return 'blue';
  return 'amber';
}

const childOptions = computed(() =>
  children.value.map((child) => ({
    label: `${child.childNo || ''} ${child.name || ''}`.trim(),
    value: String(child.id),
  })),
);

const assessmentOptions = computed(() =>
  completedList.value.map((row) => ({
    label: `${row.assessmentNo ?? '-'} · ${typeText(row.assessType)} · ${
      row.assessDate ?? '-'
    } · 总分 ${displayValue(row.totalScore)}`,
    value: String(row.id),
  })),
);
const baseOptions = computed(() =>
  assessmentOptions.value.filter((opt) => opt.value !== targetId.value),
);
const targetOptions = computed(() =>
  assessmentOptions.value.filter((opt) => opt.value !== baseId.value),
);

async function loadChildren() {
  const res = await getFocusChildListApi(
    { currentPage: 1, pageSize: 200 },
    {},
  ).catch(() => ({ items: [], total: 0 }));
  children.value = res.items;
}

async function loadCompleted() {
  if (!selectedChildId.value) {
    completedList.value = [];
    return;
  }
  listLoading.value = true;
  try {
    const res = await getFocusAssessmentListApi(
      { currentPage: 1, pageSize: 100 },
      { childId: selectedChildId.value, status: '3' },
    );
    completedList.value = res.items;
  } finally {
    listLoading.value = false;
  }
}

function handleChildChange(value: unknown) {
  selectedChildId.value =
    value === undefined || value === null || value === ''
      ? undefined
      : String(value);
  baseId.value = undefined;
  targetId.value = undefined;
  result.value = undefined;
  void loadCompleted();
}

function handleSelectionChange() {
  result.value = undefined;
}

async function runCompare() {
  if (!baseId.value || !targetId.value) {
    message.warning('请选择基线与目标评估');
    return;
  }
  if (baseId.value === targetId.value) {
    message.warning('请选择两次不同的评估进行对比');
    return;
  }
  comparing.value = true;
  try {
    result.value = await compareFocusAssessmentApi({
      baseId: baseId.value,
      targetId: targetId.value,
    });
  } catch {
    result.value = undefined;
  } finally {
    comparing.value = false;
  }
}

const dimensions = computed<FocusAssessmentCompareDimension[]>(
  () => result.value?.dimensions ?? [],
);
const radarLabels = computed(() =>
  dimensions.value.map((dim) => dim.dimensionName),
);
const radarRawTexts = computed(() => [
  dimensions.value.map((dim) => dim.baseText || '未评估'),
  dimensions.value.map((dim) => dim.targetText || '未评估'),
]);

function ratioOf(score?: null | number | string, max?: null | number | string) {
  if (score === undefined || score === null || score === '') return null;
  if (max === undefined || max === null || max === '') return null;
  const scoreValue = Number(score);
  const maxValue = Number(max);
  if (Number.isNaN(scoreValue) || Number.isNaN(maxValue) || maxValue <= 0) {
    return null;
  }
  return (scoreValue / maxValue) * 100;
}

const radarSeries = computed(() => ({
  base: dimensions.value.map((dim) =>
    dim.baseEvaluated === true ? ratioOf(dim.baseScore, dim.maxScore) : null,
  ),
  target: dimensions.value.map((dim) =>
    dim.targetEvaluated === true
      ? ratioOf(dim.targetScore, dim.maxScore)
      : null,
  ),
}));
const radarChartSeries = computed(() => [
  { color: BASE_COLOR, name: '基线评估', values: radarSeries.value.base },
  { color: TARGET_COLOR, name: '目标评估', values: radarSeries.value.target },
]);

function sideThresholdText(side: FocusAssessmentCompareSide) {
  const version = side.thresholdVersionName || side.thresholdVersionCode || '-';
  return version;
}
function sideCalibrated(side: FocusAssessmentCompareSide) {
  return side.thresholdCalibrated === '1';
}

const columns = [
  { dataIndex: 'dimensionCode', title: '维度编码', width: 110 },
  { dataIndex: 'dimensionName', title: '维度名称', width: 150 },
  { dataIndex: 'baseText', title: '基线得分', width: 110 },
  { dataIndex: 'targetText', title: '目标得分', width: 110 },
  { dataIndex: 'deltaText', title: '差值（目标-基线）', width: 140 },
  { dataIndex: 'trend', title: '变化', width: 100 },
  { dataIndex: 'maxScore', title: '满分参考', width: 100 },
];

function backToList() {
  router.push('/focus/assessment/index');
}

onMounted(async () => {
  await loadChildren();
  const qChild = queryString(route.query.childId);
  const qBase = queryString(route.query.baseId);
  const qTarget = queryString(route.query.targetId);
  if (qChild) {
    selectedChildId.value = qChild;
    await loadCompleted();
    const ids = new Set(completedList.value.map((row) => String(row.id)));
    if (qBase && ids.has(qBase)) baseId.value = qBase;
    if (qTarget && ids.has(qTarget)) targetId.value = qTarget;
    if (baseId.value && targetId.value) {
      await runCompare();
    }
  }
});
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="backToList">返回评估列表</Button>
      <span class="ml-2 text-base font-medium">复评对比</span>
    </div>

    <div class="compare-page">
      <div class="compare-filter-card">
        <div class="compare-filter-item">
          <span class="compare-filter-label">儿童</span>
          <Select
            :loading="listLoading"
            :options="childOptions"
            :value="selectedChildId"
            class="compare-filter-control"
            option-filter-prop="label"
            placeholder="请选择儿童"
            show-search
            @change="handleChildChange"
          />
        </div>
        <div class="compare-filter-item">
          <span class="compare-filter-label">基线评估</span>
          <Select
            v-model:value="baseId"
            :disabled="!selectedChildId"
            :loading="listLoading"
            :options="baseOptions"
            class="compare-filter-control"
            option-filter-prop="label"
            placeholder="选择对照的已完成评估"
            show-search
            @change="handleSelectionChange"
          />
        </div>
        <div class="compare-filter-item">
          <span class="compare-filter-label">目标评估</span>
          <Select
            v-model:value="targetId"
            :disabled="!selectedChildId"
            :loading="listLoading"
            :options="targetOptions"
            class="compare-filter-control"
            option-filter-prop="label"
            placeholder="选择复评的已完成评估"
            show-search
            @change="handleSelectionChange"
          />
        </div>
        <Button
          :disabled="!baseId || !targetId || baseId === targetId"
          :loading="comparing"
          class="compare-filter-btn"
          type="primary"
          @click="runCompare"
        >
          开始对比
        </Button>
      </div>

      <Alert
        v-if="!selectedChildId"
        message="请选择儿童，再选择两次已完成的同评估框架版本评估进行对比。"
        show-icon
        type="info"
      />
      <Alert
        v-else-if="!listLoading && completedList.length < 2"
        :message="`该儿童已完成评估不足 2 次（当前 ${completedList.length} 次），暂无法进行复评对比。`"
        show-icon
        type="warning"
      />

      <Spin :spinning="listLoading || comparing">
        <div v-if="result" class="compare-result">
          <Alert :message="result.disclaimer" show-icon type="info" />

          <div class="compare-side-grid">
            <div class="compare-side-card">
              <div class="compare-side-head">
                <span class="compare-side-tag compare-side-tag--base">
                  基线评估
                </span>
                <span class="compare-side-no">
                  {{ result.base.assessmentNo || '-' }}
                </span>
                <BaseStatusTag
                  v-if="result.base.thresholdVersionId"
                  :text="sideCalibrated(result.base) ? '已校准' : '未校准'"
                  :tone="sideCalibrated(result.base) ? 'green' : 'amber'"
                />
              </div>
              <div class="compare-side-total">
                <span class="compare-sub">总分</span>
                <b>{{ displayValue(result.base.totalScore) }}</b>
                <span class="compare-sub">
                  {{
                    result.base.gradeLabel ||
                    result.base.distributionLabel ||
                    '未校准，不输出分级'
                  }}
                </span>
              </div>
              <div class="compare-side-meta">
                <span>类型：{{ typeText(result.base.assessType) }}</span>
                <span>日期：{{ result.base.assessDate || '-' }}</span>
                <span>评估人：{{ result.base.assessorName || '-' }}</span>
                <span>复核人：{{ result.base.reviewerName || '-' }}</span>
                <span>阈值：{{ sideThresholdText(result.base) }}</span>
              </div>
            </div>

            <div class="compare-side-card compare-side-card--target">
              <div class="compare-side-head">
                <span class="compare-side-tag compare-side-tag--target">
                  目标评估
                </span>
                <span class="compare-side-no">
                  {{ result.target.assessmentNo || '-' }}
                </span>
                <BaseStatusTag
                  v-if="result.target.thresholdVersionId"
                  :text="sideCalibrated(result.target) ? '已校准' : '未校准'"
                  :tone="sideCalibrated(result.target) ? 'green' : 'amber'"
                />
              </div>
              <div class="compare-side-total">
                <span class="compare-sub">总分</span>
                <b>{{ displayValue(result.target.totalScore) }}</b>
                <span class="compare-sub">
                  {{
                    result.target.gradeLabel ||
                    result.target.distributionLabel ||
                    '未校准，不输出分级'
                  }}
                </span>
              </div>
              <div class="compare-side-meta">
                <span>类型：{{ typeText(result.target.assessType) }}</span>
                <span>日期：{{ result.target.assessDate || '-' }}</span>
                <span>评估人：{{ result.target.assessorName || '-' }}</span>
                <span>复核人：{{ result.target.reviewerName || '-' }}</span>
                <span>阈值：{{ sideThresholdText(result.target) }}</span>
              </div>
            </div>
          </div>

          <div class="compare-card">
            <div class="compare-card__head">
              <h3 class="compare-card__title">维度叠加雷达</h3>
              <span class="compare-sub">
                按维度得分率叠加；缺失维度保持为空，不按 0 分绘制
              </span>
            </div>
            <AssessmentRadarChart
              :labels="radarLabels"
              :raw-texts="radarRawTexts"
              :series="radarChartSeries"
            />
          </div>

          <div class="compare-card">
            <div class="compare-card__head">
              <h3 class="compare-card__title">差值汇总</h3>
              <span class="compare-sub">
                差值 = 目标评估得分 - 基线评估得分
              </span>
            </div>
            <div class="compare-summary-grid">
              <div class="compare-summary-item">
                <span class="compare-sub">总分变化</span>
                <b>
                  {{ displayValue(result.summary?.baseTotalScore) }} →
                  {{ displayValue(result.summary?.targetTotalScore) }}
                </b>
                <span class="compare-summary-delta">
                  {{ displayValue(result.summary?.totalDelta) }}
                </span>
                <BaseStatusTag
                  :text="result.summary?.totalTrend || '未评估'"
                  :tone="trendTone(result.summary?.totalTrend)"
                />
              </div>
              <div class="compare-summary-item">
                <span class="compare-sub">提高</span>
                <b>{{ result.summary?.improvedCount ?? 0 }}</b>
                <span class="compare-sub">个维度</span>
              </div>
              <div class="compare-summary-item">
                <span class="compare-sub">持平</span>
                <b>{{ result.summary?.flatCount ?? 0 }}</b>
                <span class="compare-sub">个维度</span>
              </div>
              <div class="compare-summary-item">
                <span class="compare-sub">下降</span>
                <b>{{ result.summary?.declinedCount ?? 0 }}</b>
                <span class="compare-sub">个维度</span>
              </div>
              <div class="compare-summary-item">
                <span class="compare-sub">未评估</span>
                <b>{{ result.summary?.notEvaluatedCount ?? 0 }}</b>
                <span class="compare-sub">个维度（任一侧缺失）</span>
              </div>
            </div>
          </div>

          <div class="compare-card">
            <div class="compare-card__head">
              <h3 class="compare-card__title">维度差值表</h3>
              <span class="compare-sub">
                缺失维度显示「未评估」，不补 0；变化方向仅使用提高 / 持平 / 下降
              </span>
            </div>
            <Table
              :columns="columns"
              :data-source="result.dimensions"
              :pagination="false"
              :scroll="{ x: 820 }"
              row-key="dimensionCode"
              size="small"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.dataIndex === 'dimensionCode'">
                  <span class="compare-code">{{ record.dimensionCode }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'dimensionName'">
                  <span>{{ record.dimensionName }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'baseText'">
                  <span>{{ record.baseText || '未评估' }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'targetText'">
                  <span>{{ record.targetText || '未评估' }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'deltaText'">
                  <span>{{ record.deltaText || '未评估' }}</span>
                </template>
                <template v-else-if="column.dataIndex === 'trend'">
                  <BaseStatusTag
                    :text="record.trend || '未评估'"
                    :tone="trendTone(record.trend)"
                  />
                </template>
                <template v-else-if="column.dataIndex === 'maxScore'">
                  <span>{{ displayValue(record.maxScore) }}</span>
                </template>
              </template>
            </Table>
          </div>
        </div>
        <div v-else-if="!comparing" class="compare-empty">
          选择儿童与两次已完成评估后点击「开始对比」，查看叠加雷达与维度差值。
        </div>
      </Spin>
    </div>
  </BasePage>
</template>

<style scoped>
.compare-page {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.compare-filter-card {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: flex-end;
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.compare-filter-item {
  display: flex;
  flex: 1 1 220px;
  flex-direction: column;
  gap: 4px;
  min-width: 200px;
}

.compare-filter-label {
  font-size: 12px;
  color: var(--base-muted);
}

.compare-filter-control {
  width: 100%;
}

.compare-filter-btn {
  flex: 0 0 auto;
}

.compare-result {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.compare-side-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: var(--base-space-4);
}

.compare-side-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.compare-side-card--target {
  border-color: var(--base-primary-100);
}

.compare-side-head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.compare-side-tag {
  padding: 2px 8px;
  font-size: 12px;
  font-weight: 600;
  border-radius: var(--base-radius-sm);
}

.compare-side-tag--base {
  color: #1d4ed8;
  background: #dbeafe;
}

.compare-side-tag--target {
  color: #047857;
  background: #d1fae5;
}

.compare-side-no {
  font-size: 14px;
  font-weight: 600;
  color: var(--base-ink);
}

.compare-side-total {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
}

.compare-side-total b {
  font-size: 24px;
  color: var(--base-ink);
}

.compare-side-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2) var(--base-space-3);
  font-size: 12px;
  color: var(--base-muted);
}

.compare-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.compare-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
  justify-content: space-between;
}

.compare-card__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.compare-sub {
  font-size: 12px;
  color: var(--base-muted);
}

.compare-summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: var(--base-space-3);
}

.compare-summary-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--base-space-3);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-md);
}

.compare-summary-item b {
  font-size: 18px;
  color: var(--base-ink);
}

.compare-summary-delta {
  font-size: 13px;
  font-weight: 600;
  color: var(--base-ink);
}

.compare-code {
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.compare-empty {
  padding: var(--base-space-5);
  font-size: 13px;
  color: var(--base-muted);
  text-align: center;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}
</style>
