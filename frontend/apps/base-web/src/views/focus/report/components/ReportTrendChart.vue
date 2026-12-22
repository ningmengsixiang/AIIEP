<script lang="ts" setup>
import type { FocusReportTrendPoint } from '#/api/focus/report';

import { computed } from 'vue';

defineOptions({ name: 'ReportTrendChart' });

const props = withDefaults(
  defineProps<{
    dimensionCodes?: string[];
    dimensionNames?: Record<string, string>;
    points: FocusReportTrendPoint[];
  }>(),
  {
    dimensionCodes: () => [],
    dimensionNames: () => ({}),
  },
);

const W = 760;
const H = 280;
const PAD = { bottom: 52, left: 46, right: 26, top: 26 };
const COLORS = [
  '#2563eb',
  '#059669',
  '#d97706',
  '#7c3aed',
  '#db2777',
  '#0891b2',
  '#65a30d',
  '#dc2626',
  '#4f46e5',
];

function toNum(value: unknown) {
  const n = Number(value);
  return Number.isFinite(n) ? Math.max(0, Math.min(100, n)) : 0;
}

function xFor(index: number, count: number) {
  const innerW = W - PAD.left - PAD.right;
  if (count <= 1) return PAD.left + innerW / 2;
  return PAD.left + (innerW * index) / (count - 1);
}

function yFor(value: number) {
  const innerH = H - PAD.top - PAD.bottom;
  return PAD.top + innerH * (1 - value / 100);
}

const avgPoints = computed(() =>
  props.points.map((p, i) => ({
    value: toNum(p.currentAvgRatio),
    x: xFor(i, props.points.length),
    y: yFor(toNum(p.currentAvgRatio)),
  })),
);
const basePoints = computed(() =>
  props.points.map((p, i) => ({
    value: toNum(p.baseAvgRatio),
    x: xFor(i, props.points.length),
    y: yFor(toNum(p.baseAvgRatio)),
  })),
);
const avgPolyline = computed(() =>
  avgPoints.value.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '),
);
const basePolyline = computed(() =>
  basePoints.value.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '),
);
const tickValues = [0, 25, 50, 75, 100];
const xLabels = computed(() =>
  props.points.map((p, i) => ({
    label: p.periodEnd ? String(p.periodEnd).slice(0, 10) : `第${i + 1}期`,
    x: xFor(i, props.points.length),
  })),
);
const dimensionSeries = computed(() => {
  const codes = props.dimensionCodes ?? [];
  return codes
    .map((code, idx) => {
      const hasData = props.points.some(
        (p) =>
          p.currentRatios &&
          p.currentRatios[code] !== undefined &&
          p.currentRatios[code] !== null,
      );
      const points = props.points.map((p, i) => {
        const value = toNum(p.currentRatios?.[code]);
        return { value, x: xFor(i, props.points.length), y: yFor(value) };
      });
      return {
        code,
        color: COLORS[idx % COLORS.length],
        hasData,
        name: props.dimensionNames?.[code] || code,
        points,
        polyline: points
          .map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`)
          .join(' '),
      };
    })
    .filter((s) => s.hasData);
});
</script>

<template>
  <div class="rtc-wrap" data-testid="report-trend-chart">
    <svg
      :viewBox="`0 0 ${W} ${H}`"
      aria-label="历史报告趋势图"
      class="rtc-svg"
      role="img"
    >
      <g class="rtc-grid">
        <template v-for="tick in tickValues" :key="tick">
          <line
            :x1="PAD.left"
            :x2="W - PAD.right"
            :y1="yFor(tick)"
            :y2="yFor(tick)"
            stroke="#e2e8f0"
            stroke-width="1"
          />
          <text
            :x="PAD.left - 10"
            :y="yFor(tick) + 4"
            fill="#64748b"
            font-size="11"
            text-anchor="end"
          >
            {{ tick }}%
          </text>
        </template>
      </g>

      <g class="rtc-axis">
        <line
          :x1="PAD.left"
          :x2="PAD.left"
          :y1="PAD.top"
          :y2="H - PAD.bottom"
          stroke="#94a3b8"
          stroke-width="1"
        />
        <line
          :x1="PAD.left"
          :x2="W - PAD.right"
          :y1="H - PAD.bottom"
          :y2="H - PAD.bottom"
          stroke="#94a3b8"
          stroke-width="1"
        />
        <text
          v-for="item in xLabels"
          :key="`x-${item.x}`"
          :x="item.x"
          :y="H - PAD.bottom + 20"
          fill="#64748b"
          font-size="11"
          text-anchor="middle"
        >
          {{ item.label }}
        </text>
      </g>

      <polyline
        v-if="basePoints.length > 0"
        class="rtc-base-line"
        :points="basePolyline"
        fill="none"
        stroke="#94a3b8"
        stroke-dasharray="6 5"
        stroke-width="2"
      />
      <polyline
        v-if="avgPoints.length > 0"
        class="rtc-avg-line"
        :points="avgPolyline"
        fill="none"
        stroke="#2563eb"
        stroke-width="3"
      />

      <g v-for="series in dimensionSeries" :key="series.code">
        <polyline
          :points="series.polyline"
          fill="none"
          :stroke="series.color"
          stroke-width="1.5"
          stroke-opacity="0.75"
        />
        <circle
          v-for="(pt, idx) in series.points"
          :key="`${series.code}-${idx}`"
          :cx="pt.x"
          :cy="pt.y"
          :fill="series.color"
          r="3"
        />
      </g>

      <g v-for="(pt, idx) in avgPoints" :key="`avg-${idx}`">
        <circle
          class="rtc-avg-dot"
          :cx="pt.x"
          :cy="pt.y"
          fill="#fff"
          r="5"
          stroke="#2563eb"
          stroke-width="3"
        />
        <text
          :x="pt.x"
          :y="pt.y - 10"
          fill="#1e40af"
          font-size="11"
          font-weight="600"
          text-anchor="middle"
        >
          {{ pt.value.toFixed(1) }}%
        </text>
      </g>
    </svg>

    <div class="rtc-legend">
      <span class="rtc-legend__item">
        <i class="rtc-swatch" style="background: #2563eb"></i>
        当前平均表现
      </span>
      <span class="rtc-legend__item">
        <i class="rtc-swatch rtc-swatch--dashed"></i>
        基线平均表现
      </span>
      <span
        v-for="series in dimensionSeries"
        :key="series.code"
        class="rtc-legend__item"
      >
        <i class="rtc-swatch" :style="{ background: series.color }"></i>
        {{ series.name }}
      </span>
    </div>
  </div>
</template>

<style scoped>
.rtc-wrap {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 8px 10px 4px;
  background: #f8fafc;
  border-radius: 10px;
}

.rtc-svg {
  width: 100%;
  height: auto;
  min-height: 220px;
}

.rtc-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: #475569;
}

.rtc-legend__item {
  display: inline-flex;
  gap: 5px;
  align-items: center;
}

.rtc-swatch {
  display: inline-block;
  width: 20px;
  height: 3px;
  border-radius: 2px;
}

.rtc-swatch--dashed {
  background: repeating-linear-gradient(
    to right,
    #94a3b8 0 6px,
    transparent 6px 10px
  );
}
</style>
