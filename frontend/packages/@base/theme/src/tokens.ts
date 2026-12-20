/**
 * 多租户管理平台 — 设计 Token
 *
 * 与 docs/UI规范.md 一一对应，修改需两项目同步。
 * 主色：图灵紫（品牌主色）；辅助色：鎏金 / 铜褐 / 竹青（点缀）。
 */

/** 主色:图灵紫(#7c3aed 为 600 基准,呼应图灵软件工厂品牌) */
export const primary = {
  50: '#f5f3ff',
  100: '#ede9fe',
  200: '#ddd6fe',
  300: '#c4b5fd',
  400: '#a78bfa',
  500: '#8b5cf6',
  600: '#7c3aed',
  700: '#6d28d9',
  800: '#5b21b6',
  900: '#4c1d95',
  950: '#2e1065',
} as const;

/** 辅助色:鎏金(#C9A55C 为 500 基准) */
export const gold = {
  50: '#FAF6EC',
  100: '#F3EAD2',
  200: '#E7D5A6',
  300: '#DABE7A',
  400: '#D1B16B',
  500: '#C9A55C',
  600: '#B08F49',
  700: '#8F7339',
  800: '#6F582C',
  900: '#524220',
} as const;

/** 辅助色:铜褐 */
export const bronze = {
  light: '#B89571',
  base: '#8C6B3F',
  dark: '#6B4E2C',
} as const;

/** 辅助色:竹青(点缀) */
export const bamboo = {
  light: '#6E9A88',
  base: '#4C7A67',
  dark: '#3A5F50',
} as const;

/** 功能色 */
export const functional = {
  success: '#52A877',
  successBg: '#E8F5EE',
  warning: '#C58A1F',
  warningBg: '#FDF3E0',
  error: '#E05252',
  errorBg: '#FDEEEE',
  /** 信息色跟随主色 */
  info: primary[600],
  infoBg: primary[50],
} as const;

/** 中性色(带蓝相的灰阶) */
export const neutral = {
  50: '#F7F9FC',
  100: '#EEF2F7',
  200: '#E2E8F0',
  300: '#CBD5E1',
  400: '#94A3B8',
  500: '#64748B',
  600: '#475569',
  700: '#334155',
  800: '#1E293B',
  900: '#0F172A',
} as const;

/** 文字与线条(app-design 工作台) */
export const ink = {
  base: '#1C2B45',
  secondary: '#42506B',
  muted: '#7A89A6',
  line: '#E6ECF5',
} as const;

/**
 * 分类色(非语义):同一字段多个取值按顺序轮换取色,保证同屏不同取值颜色可辨。
 * 所有色值在白底上均可读,不得用于表达好坏/风险语义(那是功能色的职责)。
 */
export const categorical = {
  blue: '#3056D3',
  teal: '#0F766E',
  purple: '#6D28D9',
  orange: '#C2410C',
  rose: '#E11D48',
  green: '#2F7D4F',
  amber: '#A16207',
  brown: bronze.base,
  magenta: '#AE0FED',
  red: functional.error,
} as const;

export type CategoricalTone = keyof typeof categorical;

/** 分类色分配顺序(不含 red,红色仅保留给风险语义) */
export const categoricalOrder: CategoricalTone[] = [
  'blue',
  'teal',
  'purple',
  'orange',
  'rose',
  'green',
  'amber',
  'brown',
];

/** 语义化快捷引用 */
export const brandColors = {
  primary: primary[600],
  primaryHover: '#8b5cf6',
  primaryActive: primary[700],
  gold: gold[500],
  bronze: bronze.base,
  bamboo: bamboo.base,
} as const;

/** 字体 */
export const typography = {
  fontFamily: `-apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif`,
  fontSize: {
    xs: 12,
    sm: 13,
    base: 14,
    md: 16,
    lg: 18,
    xl: 20,
    '2xl': 24,
    '3xl': 28,
    '4xl': 34,
  },
  fontWeight: {
    regular: 400,
    medium: 500,
    semibold: 600,
    bold: 700,
  },
  lineHeight: {
    tight: 1.3,
    base: 1.5,
    relaxed: 1.7,
  },
} as const;

/** 间距(4px 基元) */
export const spacing = {
  1: 4,
  2: 8,
  3: 12,
  4: 16,
  5: 20,
  6: 24,
  8: 32,
  10: 40,
  12: 48,
  16: 64,
} as const;

/** 圆角 */
export const borderRadius = {
  sm: 4,
  md: 8,
  lg: 12,
  xl: 16,
  /** 悬浮顶栏 */
  '2xl': 22,
  /** 统计卡片 */
  stat: 24,
  /** 侧边栏 / 内容大卡片 */
  card: 26,
  full: 9999,
} as const;

/** 阴影 */
export const boxShadow = {
  sm: '0 1px 4px rgb(76 29 149 / 8%)',
  md: '0 4px 10px rgb(124 58 237 / 12%)',
  lg: '0 12px 28px rgb(76 29 149 / 14%)',
  /** 卡片柔和阴影(顶栏 / 侧栏 / 内容卡片) */
  card: '0 6px 24px rgb(91 33 182 / 8%), 0 1px 3px rgb(91 33 182 / 5%)',
  /** 卡片 hover 上浮 */
  cardHover: '0 14px 32px rgb(91 33 182 / 13%)',
  /** 菜单激活渐变 pill 投影(四周均匀扩散) */
  menuActive: '0 2px 12px rgb(124 58 237 / 28%)',
} as const;

/** 布局常量(与 vben preferences 对应) */
export const layout = {
  sidebarWidth: 260,
  sidebarCollapsedWidth: 60,
  headerHeight: 64,
  tabbarHeight: 38,
  contentMaxWidth: 1200,
  pagePadding: 24,
  cardGap: 24,
} as const;
