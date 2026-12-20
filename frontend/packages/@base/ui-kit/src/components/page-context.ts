import type { InjectionKey } from 'vue';

/** BasePage 是否已在祖先中渲染(用于嵌套页面模板避免双层内容区留白) */
export const BASE_PAGE_CONTEXT: InjectionKey<boolean> = Symbol('base-page');
