<script lang="ts" setup>
import { computed } from 'vue';

interface RadarSeriesInput {
  color?: string;
  name: string;
  /** 归一化得分率（0–100）；null 表示未评估，不按 0 绘制 */
  values: (null | number)[];
}

const props = withDefaults(
  defineProps<{
    labels: string[];
    rawTexts?: string[][];
    series: RadarSeriesInput[];
  }>(),
  { rawTexts: () => [] },
);

const WIDTH = 560;
const HEIGHT = 470;
const CX = 280;
const CY = 225;
const RADIUS = 140;
const PALETTE = ['#2563eb', '#059669', '#d97706'];
const LEVELS = [25, 50, 75, 100];

const axisCount = computed(() => Math.max(props.labels.length, 1));

function angle(index: number) {
  return -Math.PI / 2 + (2 * Math.PI * index) / axisCount.value;
}

function point(index: number, percent: number) {
  const ratio = Math.max(0, Math.min(100, percent)) / 100;
  const angleValue = angle(index);
  return {
    x: CX + Math.cos(angleValue) * RADIUS * ratio,
    y: CY + Math.sin(angleValue) * RADIUS * ratio,
  };
}

function toPoints(points: { x: number | string; y: number | string }[]) {
  return points
    .map((p) => `${Number(p.x).toFixed(1)},${Number(p.y).toFixed(1)}`)
    .join(' ');
}

const gridPolygons = computed(() =>
  LEVELS.map((level) => ({
    level,
    points: toPoints(props.labels.map((_, index) => point(index, level))),
  })),
);

const axes = computed(() =>
  props.labels.map((_, index) => {
    const outer = point(index, 100);
    return { x2: outer.x.toFixed(1), y2: outer.y.toFixed(1) };
  }),
);

const labelPositions = computed(() =>
  props.labels.map((label, index) => {
    const angleValue = angle(index);
    const x = CX + Math.cos(angleValue) * (RADIUS + 28);
    const y = CY + Math.sin(angleValue) * (RADIUS + 28);
    let textAnchor: 'end' | 'middle' | 'start' = 'middle';
    if (x > CX + 12) textAnchor = 'start';
    else if (x < CX - 12) textAnchor = 'end';
    return { label, textAnchor, x: x.toFixed(1), y: y.toFixed(1) };
  }),
);

const renderedSeries = computed(() =>
  props.series.map((item, seriesIndex) => {
    const color =
      item.color ?? PALETTE[seriesIndex % PALETTE.length] ?? '#2563eb';
    const points = item.values.map((value, axisIndex) => {
      if (value === null || value === undefined || Number.isNaN(value)) {
        return null;
      }
      const pos = point(axisIndex, value);
      return {
        axisIndex,
        raw: props.rawTexts?.[seriesIndex]?.[axisIndex] ?? String(value),
        value,
        x: pos.x.toFixed(1),
        y: pos.y.toFixed(1),
      };
    });
    const validPoints = points.filter(
      (p): p is NonNullable<typeof p> => p !== null,
    );
    const allValid = validPoints.length === axisCount.value;
    return {
      allValid,
      color,
      key: `${item.name}-${seriesIndex}`,
      name: item.name,
      points: validPoints,
      polygon: toPoints(validPoints),
    };
  }),
);
</script>

<template>
  <div class="radar-chart">
    <svg
      :aria-label="`评估维度雷达图：${series.map((s) => s.name).join('、')}`"
      :viewBox="`0 0 ${WIDTH} ${HEIGHT}`"
      class="radar-chart__svg"
      role="img"
    >
      <g class="radar-chart__grid">
        <polygon
          v-for="poly in gridPolygons"
          :key="poly.level"
          :points="poly.points"
        />
        <line
          v-for="(axis, index) in axes"
          :key="`axis-${index}`"
          :x1="CX"
          :x2="axis.x2"
          :y1="CY"
          :y2="axis.y2"
        />
      </g>

      <g
        v-for="item in renderedSeries"
        :key="item.key"
        class="radar-chart__series"
      >
        <polygon
          v-if="item.allValid && item.points.length >= 3"
          :fill="item.color"
          :points="item.polygon"
          :stroke="item.color"
        />
        <polyline
          v-else-if="item.points.length > 1"
          :points="item.polygon"
          :stroke="item.color"
        />
        <circle
          v-for="pt in item.points"
          :key="`${item.key}-${pt.axisIndex}`"
          :cx="pt.x"
          :cy="pt.y"
          :fill="item.color"
          r="4"
        >
          <title>
            {{ labels[pt.axisIndex] }} · {{ item.name }}：{{ pt.raw }}
          </title>
        </circle>
      </g>

      <g class="radar-chart__labels">
        <text
          v-for="item in labelPositions"
          :key="item.label"
          :text-anchor="item.textAnchor"
          :x="item.x"
          :y="item.y"
          dominant-baseline="middle"
        >
          {{ item.label }}
        </text>
      </g>
    </svg>

    <div v-if="renderedSeries.length > 1" class="radar-chart__legend">
      <span
        v-for="item in renderedSeries"
        :key="`legend-${item.key}`"
        class="radar-chart__legend-item"
      >
        <i :style="{ backgroundColor: item.color }"></i>
        {{ item.name }}
      </span>
    </div>
  </div>
</template>

<style scoped>
.radar-chart {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  align-items: center;
  width: 100%;
}

.radar-chart__svg {
  width: 100%;
  max-width: 560px;
  height: auto;
}

.radar-chart__grid polygon {
  fill: none;
  stroke: var(--base-line);
  stroke-width: 1;
}

.radar-chart__grid line {
  stroke: var(--base-line);
  stroke-width: 1;
}

.radar-chart__series polygon {
  fill-opacity: 0.18;
  stroke-width: 2;
}

.radar-chart__series polyline {
  fill: none;
  stroke-width: 2;
}

.radar-chart__labels text {
  font-size: 12px;
  fill: var(--base-muted);
}

.radar-chart__legend {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  justify-content: center;
  font-size: 12px;
  color: var(--base-muted);
}

.radar-chart__legend-item {
  display: inline-flex;
  gap: 6px;
  align-items: center;
}

.radar-chart__legend-item i {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
</style>
