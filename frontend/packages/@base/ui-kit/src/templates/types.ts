/**
 * 页面模板公共 props / slots 类型(从 .vue re-export 用)
 */
import type { VbenFormProps } from '@vben/common-ui';
import type { VxeTableGridOptions } from '@vben/plugins/vxe-table';

/** 卡片页响应式列数配置(对应 ui-spec 04 章响应式断点) */
export interface BaseCardPageCols {
  /** ≥1024px 列数,默认 3 */
  lg?: number;
  /** ≥640px 列数,默认 2 */
  sm?: number;
  /** ≥1280px 列数,默认 4 */
  xl?: number;
  /** <640px 列数,默认 1 */
  xs?: number;
}

export interface BaseSearchTablePageProps<
  T extends Record<string, any> = Record<string, any>,
> {
  /**
   * vben 查询表单配置(与应用 adapter 的 VbenFormProps 同源的宽松版),
   * 不传则不渲染查询区
   */
  formOptions?: VbenFormProps;
  /** VXE Table 配置(columns / proxyConfig / toolbarConfig 等) */
  gridOptions: VxeTableGridOptions<T>;
}

export interface BaseCardPageProps<T = Record<string, any>> {
  /** 响应式列数,默认 { xs: 1, sm: 2, lg: 3, xl: 4 } */
  cols?: BaseCardPageCols;
  /** 卡片数据列表 */
  items?: T[];
  /** 加载态(卡片栅格区域 Spin 遮罩) */
  loading?: boolean;
}

export interface BaseListPageProps<T = Record<string, any>> {
  /** 列表数据 */
  items?: T[];
  /** 加载态(列表区域 Spin 遮罩) */
  loading?: boolean;
}
