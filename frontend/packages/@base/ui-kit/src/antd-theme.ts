/**
 * antd ConfigProvider theme 静态配置(对应 ui-spec 03/05/06/07/08 章)
 *
 * 只声明**静态部分**(圆角、字号、控件高度、文字/边框色);
 * 主色不设——由 app.vue 的 useAntdDesignTokens 从 preferences 动态供给,
 * 两处 token 在 ConfigProvider 上合并(动态优先)。
 * 值全部引用 @base/theme 的 tokens.ts 常量,禁止手写魔法值。
 */
import type { ThemeConfig } from 'ant-design-vue/es/config-provider/context';

import {
  borderRadius,
  boxShadow,
  ink,
  neutral,
  spacing,
  typography,
} from '@base/theme';

export const baseAntdTheme: ThemeConfig = {
  token: {
    /** 基础圆角:按钮/表格容器 md(8px),见 ui-spec 03 章 */
    borderRadius: borderRadius.md,
    /** 大圆角:弹窗/抽屉 lg(12px) */
    borderRadiusLG: borderRadius.lg,
    /** 小圆角:输入框/标签/分页 sm(4px) */
    borderRadiusSM: borderRadius.sm,
    /** 控件高度统一 32px(middle),见 ui-spec 06 章 */
    controlHeight: 32,
    fontFamily: typography.fontFamily,
    fontSize: typography.fontSize.base,
    colorText: ink.base,
    colorTextSecondary: ink.secondary,
    colorBorder: neutral[200],
    colorBorderSecondary: ink.line,
    boxShadow: boxShadow.md,
  },
  components: {
    Button: {
      borderRadius: borderRadius.md,
      controlHeight: 32,
      fontSize: typography.fontSize.base,
    },
    Table: {
      borderRadius: borderRadius.md,
      colorBorderSecondary: ink.line,
      fontSize: typography.fontSize.base,
    },
    Card: {
      /** 卡片圆角 xl(16px,平台标志性圆角),见 ui-spec 03 章 */
      borderRadiusLG: borderRadius.xl,
      colorBorderSecondary: ink.line,
      /** 卡片内边距 24px(spacing.6) */
      paddingLG: spacing[6],
      boxShadow: boxShadow.card,
    },
    Modal: {
      borderRadiusLG: borderRadius.lg,
      /** 弹窗标题 16px semibold,见 ui-spec 07 章 */
      fontSizeHeading5: typography.fontSize.md,
      boxShadow: boxShadow.lg,
    },
    Form: {
      fontSize: typography.fontSize.base,
    },
    Pagination: {
      borderRadius: borderRadius.sm,
      controlHeight: 32,
    },
  },
};
