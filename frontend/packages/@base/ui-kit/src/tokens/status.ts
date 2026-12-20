/**
 * 状态语义字典(对应 ui-spec 01 章·功能色)
 *
 * ⚠️ 单一映射源:本文件是 base 语义色的唯一出处。任何组件(标签/图表/卡片)
 * 都只能从这里取色,禁止本地再写一份色表,禁止出现裸色值。
 * 六档语义映射到 @base/theme 的功能色与主色,CSS 变量 --base-sem-* 在
 * src/styles/tokens.css 中定义,与本文件 SEMANTIC_VAR 一一对应。
 */
import {
  categorical,
  categoricalOrder,
  functional,
  gold,
  neutral,
  primary,
} from '@base/theme';

/** 分类色:同一字段不同取值轮换取色(非语义,仅做区分) */
export type BaseTone = keyof typeof categorical;

/** 分类色 → CSS 变量名(与 theme index.css 的 --base-tone-* 对应) */
export const TONE_VAR: Record<BaseTone, string> = {
  blue: '--base-tone-blue',
  teal: '--base-tone-teal',
  purple: '--base-tone-purple',
  orange: '--base-tone-orange',
  rose: '--base-tone-rose',
  green: '--base-tone-green',
  amber: '--base-tone-amber',
  brown: '--base-tone-brown',
  magenta: '--base-tone-magenta',
  red: '--base-tone-red',
};

/** 按序取分类色(超界循环),供字典驱动字段使用 */
export function toneAt(index: number): BaseTone {
  const size = categoricalOrder.length;
  return categoricalOrder[((index % size) + size) % size] ?? 'blue';
}

/** 取值在候选值列表中的位置 → 分类色;未命中返回 undefined(组件回落语义灰) */
export function toneOfValue(
  values: readonly string[],
  value?: null | string,
): BaseTone | undefined {
  if (!value) {
    return undefined;
  }
  const index = values.indexOf(value);
  return index === -1 ? undefined : toneAt(index);
}

/** 字典字段:同字段不同取值按字典顺序取不同颜色(全局标签分色规范) */
export function dictToneOf(
  dict: readonly { dictValue?: string }[],
  value?: null | string,
): BaseTone | undefined {
  return toneOfValue(
    dict.map((item) => item.dictValue ?? ''),
    value,
  );
}

/** 风险等级 → 分类色(孕产五色:绿/黄/橙/红/紫;婚检三级:低/中/高) */
const RISK_TONE: Record<string, BaseTone> = {
  绿: 'green',
  黄: 'amber',
  橙: 'orange',
  红: 'red',
  紫: 'purple',
  低: 'green',
  中: 'amber',
  高: 'red',
};

export function riskToneOf(label: string): BaseTone | undefined {
  return RISK_TONE[label.trim().charAt(0)];
}

/** 六档语义:正常/信息/注意/风险/中性/特殊 */
export type BaseSemantic =
  | 'attention'
  | 'info'
  | 'neutral'
  | 'positive'
  | 'risk'
  | 'special';

/**
 * 六语义色(浅色底上的文字/色点/描边用)。
 * special 取鎏金 700 阶(500 阶在近白底上对比度不足,鎏金仅作重点标识点缀)。
 */
export const SEMANTIC_COLOR: Record<BaseSemantic, string> = {
  positive: functional.success,
  info: primary[600],
  attention: functional.warning,
  risk: functional.error,
  neutral: neutral[500],
  special: gold[700],
};

/** 语义 → CSS 变量名(组件优先引用变量,支持业务主题覆盖) */
export const SEMANTIC_VAR: Record<BaseSemantic, string> = {
  positive: '--base-sem-positive',
  info: '--base-sem-info',
  attention: '--base-sem-attention',
  risk: '--base-sem-risk',
  neutral: '--base-sem-neutral',
  special: '--base-sem-special',
};

/** 语义中文档名(读屏与图例用,颜色之外的第二通道,WCAG 1.4.1) */
export const SEMANTIC_LABEL: Record<BaseSemantic, string> = {
  positive: '正常',
  info: '信息',
  attention: '注意',
  risk: '风险',
  neutral: '中性',
  special: '特殊',
};

/**
 * 语义色淡底。用 `color-mix` **从 CSS 变量派生**,因此天然跟随业务主题覆盖;
 * 透明度交给 `--base-tint-pct`(默认 14%),基底为 `--base-tint-base`(默认白)。
 * 注意:此处 #FFFFFF 是淡底调和基底的兜底,不是业务色值。
 */
export const semTintFill = (base: string): string =>
  `color-mix(in srgb, ${base} var(--base-tint-pct, 14%), var(--base-tint-base, #FFFFFF))`;

/** 淡底描边:不承载文字对比度,固定 32% */
export const semTintBorder = (base: string): string =>
  `color-mix(in srgb, ${base} 32%, var(--base-tint-base, #FFFFFF))`;
