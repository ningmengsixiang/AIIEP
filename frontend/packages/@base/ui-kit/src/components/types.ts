/**
 * 组合组件公共 props 类型(从 .vue re-export 用)
 */
import type { BaseSemantic, BaseTone } from '../tokens/status';

export interface BaseStatusTagProps {
  /** 六语义之一,显式传入则覆盖文案自动映射 */
  semantic?: BaseSemantic;
  /** 状态文案(必传),未传 semantic 时据此自动查业务词库定色 */
  text: string;
  /** 分类色(非语义多值字段用,优先于 semantic):同字段不同取值必须不同色 */
  tone?: BaseTone;
}

export interface BasePageProps {
  /** 根据内容可见高度自适应(透传 vben Page),默认 true */
  autoContentHeight?: boolean;
}
