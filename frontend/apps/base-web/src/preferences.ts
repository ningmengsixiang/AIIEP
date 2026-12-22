import {
  defineOverridesPreferences,
  definePreferencesExtension,
} from '@vben/preferences';

import { brandColors } from '@base/theme';

interface WebAntdPreferencesExtension {
  defaultTableSize: number;
  enableFormFullscreen: boolean;
  reportTitle: string;
  tenantMode: 'multi' | 'single';
}

/**
 * @description 项目配置文件
 * 只需要覆盖项目中的一部分配置，不需要的配置不用覆盖，会自动使用默认配置
 * !!! 更改配置后请清空缓存，否则可能不生效
 */
export const overridesPreferences = defineOverridesPreferences({
  // overrides
  app: {
    accessMode: 'backend',
    defaultAvatar: '/home/logo.png?v=rounded',
    defaultHomePath: '/focus/workbench',
    enablePreferences: false,
    enableRefreshToken: false,
    layout: 'header-sidebar-nav',
    name: import.meta.env.VITE_APP_TITLE,
  },
  header: {
    height: 64,
  },
  logo: {
    source: '/home/logo.png?v=rounded',
  },
  copyright: {
    companyName: 'AiIEP 智能成长教育',
    companySiteLink: '',
    date: '2026',
    enable: true,
  },
  sidebar: {
    draggable: false,
    width: 260,
  },
  tabbar: {
    enable: true,
    height: 44,
    middleClickToClose: true,
    showMaximize: false,
    showMore: false,
    showRefresh: false,
    styleType: 'card',
  },
  // 关闭页面切换过渡：Vue Transition(out-in) 在部分页面卸载时会挂起，导致切换菜单后内容区空白
  transition: {
    enable: false,
  },
  theme: {
    colorPrimary: brandColors.primary,
    mode: 'light',
  },
  widget: {
    languageToggle: false,
    refresh: false,
    themeToggle: false,
    timezone: false,
  },
});

export const preferencesExtension =
  definePreferencesExtension<WebAntdPreferencesExtension>({
    tabLabel: 'preferences.antd.tabLabel',
    title: 'preferences.antd.title',
    fields: [
      {
        component: 'switch',
        defaultValue: true,
        key: 'enableFormFullscreen',
        label: 'preferences.antd.fields.enableFormFullscreen.label',
        tip: 'preferences.antd.fields.enableFormFullscreen.tip',
      },
      {
        component: 'select',
        defaultValue: 'single',
        key: 'tenantMode',
        label: 'preferences.antd.fields.tenantMode.label',
        options: [
          {
            label: 'preferences.antd.fields.tenantMode.options.single.label',
            value: 'single',
          },
          {
            label: 'preferences.antd.fields.tenantMode.options.multi.label',
            value: 'multi',
          },
        ],
      },
      {
        component: 'number',
        componentProps: {
          max: 200,
          min: 10,
          step: 10,
        },
        defaultValue: 20,
        key: 'defaultTableSize',
        label: 'preferences.antd.fields.defaultTableSize.label',
      },
      {
        component: 'input',
        defaultValue: '',
        key: 'reportTitle',
        label: 'preferences.antd.fields.reportTitle.label',
        placeholder: 'preferences.antd.fields.reportTitle.placeholder',
      },
    ],
  });
