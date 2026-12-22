<script lang="ts" setup>
import { computed } from 'vue';

const props = withDefaults(
  defineProps<{
    color?: string;
    height?: number;
    labels: string[];
    max?: null | number;
    showValues?: boolean;
    unit?: string;
    values: (null | number)[];
  }>(),
  {
    color: '#6d4aff',
    height: 220,
    max: null,
    showValues: true,
    unit: '',
  },
);

const WIDTH = 560;
const PAD_LEFT = 42;
const PAD_RIGHT = 22;
const PAD_TOP = 26;
const PAD_BOTTOM = 34;
const gradientId = `ctc-${Math.random().toString(36).slice(2, 8)}`;

const numericValues = computed(() =>
  props.values.map((v) => (v === null || v === undefined ? 0 : Number(v))),
);
const axisMax = computed(() => {
  if (props.max) {
    return props.max;
  }
  const peak = Math.max(...numericValues.value, 0);
  if (peak <= 0) {
    return 10;
  }
  const rough = peak * 1.25;
  const magnitude = 10 ** Math.floor(Math.log10(rough));
  const step = magnitude / 2 || 1;
  return Math.ceil(rough / step) * step;
});

const innerWidth = WIDTH - PAD_LEFT - PAD_RIGHT;
const innerHeight = computed(() => props.height - PAD_TOP - PAD_BOTTOM);

const xAt = (index: number) => {
  const count = props.labels.length;
  if (count <= 1) {
    return PAD_LEFT + innerWidth / 2;
  }
  return PAD_LEFT + (innerWidth * index) / (count - 1);
};
const yAt = (value: number) =>
  PAD_TOP + innerHeight.value * (1 - Math.min(1, Math.max(0, value / axisMax.value)));

const points = computed(() =>
  props.values
    .map((raw, index) => {
      if (raw === null || raw === undefined || Number.isNaN(Number(raw))) {
        return null;
      }
      const value = Number(raw);
      return {
        index,
        label: props.labels[index] ?? '',
        value,
        x: Number(xAt(index).toFixed(1)),
        y: Number(yAt(value).toFixed(1)),
      };
    })
    .filter((p): p is NonNullable<typeof p> => p !== null),
);

function smoothPath(pts: { x: number; y: number }[]) {
  if (pts.length === 0) return '';
  if (pts.length === 1) return `M ${pts[0]!.x} ${pts[0]!.y}`;
  let d = `M ${pts[0]!.x} ${pts[0]!.y}`;
  for (let i = 0; i < pts.length - 1; i++) {
    const p0 = pts[i]!;
    const p1 = pts[i + 1]!;
    // 轻微平滑的贝塞尔曲线，避免折线生硬
    const cx = (p0.x + p1.x) / 2;
    d += ` C ${cx} ${p0.y}, ${cx} ${p1.y}, ${p1.x} ${p1.y}`;
  }
  return d;
}

const linePath = computed(() => smoothPath(points.value));
const areaPath = computed(() => {
  if (points.value.length === 0) return '';
  const baseline = PAD_TOP + innerHeight.value;
  const first = points.value[0]!;
  const last = points.value[points.value.length - 1]!;
  return `${linePath.value} L ${last.x} ${baseline} L ${first.x} ${baseline} Z`;
});

const ticks = computed(() => {
  const count = 4;
  return Array.from({ length: count + 1 }, (_, i) => {
    const value = (axisMax.value * i) / count;
    return {
      label: Number.isInteger(value) ? String(value) : value.toFixed(1),
      y: Number(yAt(value).toFixed(1)),
    };
  });
});

const labels = computed(() =>
  props.labels.map((label, index) => ({
    label,
    x: xAt(index),
    anchor:
      props.labels.length <= 1
        ? 'middle'
        : index === 0
          ? 'start'
          : index === props.labels.length - 1
            ? 'end'
            : 'middle',
  })),
);
</script>

<template>
  <div class="ctc">
    <svg
      :viewBox="`0 0 ${WIDTH} ${height + 12}`"
      aria-label="变化趋势曲线图"
      class="ctc__svg"
      role="img"
    >
      <defs>
        <linearGradient :id="gradientId" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" :stop-color="color" stop-opacity="0.24" />
          <stop offset="100%" :stop-color="color" stop-opacity="0.02" />
        </linearGradient>
      </defs>

      <g class="ctc__grid">
        <template v-for="tick in ticks" :key="tick.y">
          <line
            :x1="PAD_LEFT"
            :x2="WIDTH - PAD_RIGHT"
            :y1="tick.y"
            :y2="tick.y"
            stroke-dasharray="4 4"
          />
          <text :x="PAD_LEFT - 10" :y="tick.y + 4" text-anchor="end">
            {{ tick.label }}
          </text>
        </template>
      </g>

      <path v-if="points.length > 1" :d="areaPath" :fill="`url(#${gradientId})`" />
      <path
        v-if="points.length > 1"
        :d="linePath"
        fill="none"
        :stroke="color"
        stroke-linecap="round"
        stroke-width="3"
      />

      <g v-for="pt in points" :key="pt.index">
        <line
          v-if="points.length === 1"
          :x1="pt.x"
          :x2="pt.x"
          :y1="pt.y"
          :y2="PAD_TOP + innerHeight"
          :stroke="color"
          stroke-dasharray="3 4"
          stroke-opacity="0.35"
        />
        <circle :cx="pt.x" :cy="pt.y" fill="#fff" :r="6" :stroke="color" stroke-width="3">
          <title>{{ pt.label }}：{{ pt.value }}{{ unit }}</title>
        </circle>
        <text
          v-if="showValues"
          class="ctc__value"
          :fill="color"
          :x="pt.x"
          :y="pt.y - 13"
          text-anchor="middle"
        >
          {{ pt.value }}{{ unit }}
        </text>
      </g>

      <g class="ctc__labels">
        <text
          v-for="item in labels"
          :key="item.label + item.x"
          :text-anchor="item.anchor"
          :x="item.x"
          :y="height - 4"
        >
          {{ item.label }}
        </text>
      </g>
    </svg>
  </div>
</template>

<style scoped>
.ctc {
  width: 100%;
}

.ctc__svg {
  width: 100%;
  height: auto;
  overflow: visible;
}

.ctc__grid line {
  stroke: #e9e4f8;
  stroke-width: 1;
}

.ctc__grid text {
  font-size: 11px;
  fill: #9a94b2;
}

.ctc__labels text {
  font-size: 11px;
  fill: #8b85a3;
}

.ctc__value {
  font-size: 11px;
  font-weight: 700;
}
</style>