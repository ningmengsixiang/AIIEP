/**
 * 单租户管理平台 — UI Kit 组件封装层
 *
 * 本包职责(组件封装与页面模板):
 * - styles:antd 组件主题覆写 + 语义/间距/字号变量 + 封装组件样式
 * - tokens:状态语义六档(status)
 * - antd-theme:antd ConfigProvider theme 静态配置(主色由应用 preferences 动态供给)
 * - components:组合组件(状态标签 / 标准页面容器)
 * - templates:页面模板(搜索表单页 / 卡片页 / 普通列表页)
 *
 * 铁律:包内不出现裸色值,颜色一律经 --base-* 变量或 @base/theme 常量。
 */
import './styles/index.css';

export const BASE_UI_KIT_VERSION = '0.1.0';

export { baseAntdTheme } from './antd-theme';

export { default as BasePage } from './components/BasePage.vue';
export { default as BaseServiceFrame } from './components/BaseServiceFrame.vue';
export { default as BaseStatusTag } from './components/BaseStatusTag.vue';

export type { BasePageProps, BaseStatusTagProps } from './components/types';

export { default as BaseCardPage } from './templates/BaseCardPage.vue';
export { default as BaseListPage } from './templates/BaseListPage.vue';
export { default as BaseSearchTablePage } from './templates/BaseSearchTablePage.vue';

export type {
  BaseCardPageCols,
  BaseCardPageProps,
  BaseListPageProps,
  BaseSearchTablePageProps,
} from './templates/types';
export {
  dictToneOf,
  riskToneOf,
  SEMANTIC_COLOR,
  SEMANTIC_LABEL,
  SEMANTIC_VAR,
  semTintBorder,
  semTintFill,
  TONE_VAR,
  toneAt,
  toneOfValue,
} from './tokens/status';
export type { BaseSemantic, BaseTone } from './tokens/status';
