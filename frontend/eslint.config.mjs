import { defineConfig } from '@vben/eslint-config';

export default defineConfig([
  {
    // 组件选型边界：业务页面统一 antd + @base/ui-kit，禁止混用 vben shadcn 组件。
    // 框架自带页面（views/_core）保持 vben 基线，不在此规则范围内。
    // 细则见 docs/UI规范.md 第 9 节「组件选型边界」。
    name: 'base-web/component-boundary',
    files: ['apps/base-web/src/views/**'],
    ignores: ['apps/base-web/src/views/_core/**'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          paths: [
            {
              name: '@vben/common-ui',
              message:
                '业务页面禁止使用 vben shadcn 组件（VbenButton/VbenInput/useVbenModal 等），请使用 antd + @base/ui-kit；表单/表格类型从 #/adapter/form、#/adapter/vxe-table 引入。',
            },
          ],
          patterns: [
            {
              group: ['@vben/common-ui/*'],
              message:
                '禁止从 @vben/common-ui 子路径引入，见 docs/UI规范.md 第 9 节。',
            },
            {
              group: ['@vben-core/*'],
              message:
                '禁止直接引用 @vben-core 组件，见 docs/UI规范.md 第 9 节。',
            },
          ],
        },
      ],
    },
  },
]);
