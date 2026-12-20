<script setup lang="ts">
/**
 * BaseSearchTablePage —— 搜索表单页模板(对应 ui-spec 04 章·标准页面结构 A,
 * 06 章查询表单、08 章表格;平台 80% 页面的标准形态)
 *
 * 结构统一为:页面级操作条(actions + extra 插槽) → 查询筛选条 → 表格。查询表单渲染为
 * 表格上方的一行紧凑筛选条(页签内则位于页签下方),新增/导出/批量等操作通过
 * actions 插槽放在筛选条上方,统计胶囊通过 extra 插槽渲染在同一行右侧,均不占用标题区。
 * 查询值通过包装 grid proxy query 注入,页面原有的 proxyConfig.ajax.query 无需改动。
 *
 * 前置条件:应用侧必须已通过 setupVbenVxeTable({ useVbenForm }) 注入表单工厂
 * (见应用 src/adapter/vxe-table.ts),否则 useTableForm 会抛错——本包不负责注入。
 */
import type { VxeTableGridOptions } from '@vben/plugins/vxe-table';

import type { BaseSearchTablePageProps } from './types';

import { computed, inject, ref, useSlots, watch } from 'vue';

import { useVbenForm } from '@vben/common-ui';
import { useVbenVxeGrid } from '@vben/plugins/vxe-table';

import { Button } from 'ant-design-vue';

import BasePage from '../components/BasePage.vue';
import { BASE_PAGE_CONTEXT } from '../components/page-context';

defineOptions({ name: 'BaseSearchTablePage' });

const props = withDefaults(defineProps<BaseSearchTablePageProps>(), {
  formOptions: undefined,
});

defineSlots<{
  /** Grid 其他具名插槽(form-* / expand-before / expand-after / empty / loading 等) */
  [key: string]: ((props: any) => unknown) | undefined;
  /** 页面级操作条(新增/导出/批量等),渲染在查询筛选条上方、页签下方 */
  actions?: () => unknown;
  /** 操作条右侧统计位(统计胶囊,与 actions 同行右对齐,不透传给 Grid) */
  extra?: () => unknown;
  /** 表格标题(透传给 Grid) */
  'table-title'?: (props: Record<string, any>) => unknown;
  /** 工具栏左侧操作区(批量操作按钮等,透传给 Grid) */
  'toolbar-actions'?: (props: Record<string, any>) => unknown;
  /** 工具栏右侧操作区(透传给 Grid) */
  'toolbar-tools'?: (props: Record<string, any>) => unknown;
}>();

const SEARCH_ITEM_CLASS = 'base-inline-search__item';
const SEARCH_ITEM_OVERFLOW_CLASS = 'base-inline-search__item--overflow';
/** 查询筛选区固定 8 列:操作块占 1 列,其余列给筛选项(RangePicker 占 2 列) */
const SEARCH_FIELD_SLOTS = 7;

const hasForm = computed(() => (props.formOptions?.schema?.length ?? 0) > 0);
const expanded = ref(false);

/** 超出首行容量的起始字段下标;RangePicker 占 2 块,其余占 1 块 */
function firstOverflowIndex(schema: { component?: unknown }[] = []): number {
  let used = 0;
  for (const [index, field] of schema.entries()) {
    const slots = field.component === 'RangePicker' ? 2 : 1;
    if (used + slots > SEARCH_FIELD_SLOTS) return index;
    used += slots;
  }
  return -1;
}

const hasOverflow = computed(
  () => firstOverflowIndex(props.formOptions?.schema) !== -1,
);

function toggleSearchExpanded() {
  expanded.value = !expanded.value;
}

/** 把页面查询表单压成 8 列网格:隐藏 label、压缩控件、追加查询/重置/展开按钮位 */
function buildSearchFormOptions(options = props.formOptions) {
  const source = options ?? {};
  const schema = source.schema ?? [];
  const overflowFrom = firstOverflowIndex(schema);
  return {
    ...source,
    collapsed: false,
    compact: true,
    layout: 'inline' as const,
    showCollapseButton: false,
    showDefaultActions: false,
    submitOnEnter: true,
    commonConfig: {
      ...source.commonConfig,
      colon: false,
      hideLabel: true,
      hideRequiredMark: true,
    },
    wrapperClass: 'base-inline-search__fields',
    schema: schema.map((field, index) => {
      const extraClass =
        typeof field.formItemClass === 'string' ? field.formItemClass : '';
      const classes = [SEARCH_ITEM_CLASS];
      if (extraClass) classes.push(extraClass);
      if (overflowFrom !== -1 && index >= overflowFrom) {
        classes.push(SEARCH_ITEM_OVERFLOW_CLASS);
      }
      return {
        ...field,
        formItemClass: classes.join(' '),
      };
    }),
    handleSubmit: () => {
      void doSearch();
    },
    handleReset: () => {
      void doReset();
    },
  };
}

const [SearchForm, searchFormApi] = useVbenForm(buildSearchFormOptions());

watch(
  () => props.formOptions,
  (options) => {
    if (!options) return;
    searchFormApi.setState(buildSearchFormOptions(options));
  },
);

/** 查询值注入 grid 查询:隐藏自带表单后沿用页面原有 proxyConfig.ajax.query */
function withExternalSearch<T extends Record<string, any>>(
  options: VxeTableGridOptions<T>,
) {
  const toolbarConfig = options.toolbarConfig
    ? { ...options.toolbarConfig, search: false }
    : options.toolbarConfig;
  const proxyConfig = options.proxyConfig;
  const ajax = proxyConfig?.ajax;
  if (
    !proxyConfig ||
    !ajax ||
    typeof ajax !== 'object' ||
    typeof ajax.query !== 'function'
  ) {
    return { ...options, toolbarConfig };
  }
  const originalQuery = ajax.query;
  return {
    ...options,
    toolbarConfig,
    proxyConfig: {
      ...proxyConfig,
      ajax: {
        ...ajax,
        query: async (params: any) => {
          const values = (await searchFormApi.getValues()) ?? {};
          const cleaned = Object.fromEntries(
            Object.entries(values).filter(
              ([, value]) => value !== null && value !== undefined,
            ),
          );
          return originalQuery(params, cleaned);
        },
      },
    },
  } as VxeTableGridOptions<T>;
}

const effectiveGridOptions = hasForm.value
  ? withExternalSearch(props.gridOptions)
  : props.gridOptions;

const [Grid, gridApi] = useVbenVxeGrid({ gridOptions: effectiveGridOptions });

async function doSearch() {
  try {
    await gridApi.query();
  } catch {
    // 查询失败由 grid proxy 统一提示,这里只保证按钮不抛出未处理异常
  }
}

async function doReset() {
  await searchFormApi.resetForm();
  await doSearch();
}

/** 外层已渲染 BasePage 时直接输出表格卡片,避免双层内容区留白与高度溢出 */
const insideBasePage = inject(BASE_PAGE_CONTEXT, false);
const shouldWrapPage = computed(() => !insideBasePage);

/** 暴露 gridApi(reload / query 等)与 searchFormApi,供页面层编程式操作 */
defineExpose({ gridApi, searchFormApi });

const slots = useSlots();

/** extra/actions 由操作条承载,其余插槽全部透传给 Grid */
const forwardedSlotNames = computed(() =>
  Object.keys(slots).filter((name) => name !== 'extra' && name !== 'actions'),
);
</script>

<template>
  <!-- 独立使用时(外层无 BasePage)自动包裹;嵌套在 BasePage 内时直接渲染表格卡片 -->
  <BasePage v-if="shouldWrapPage">
    <div v-if="$slots.actions || $slots.extra" class="base-action-bar">
      <slot name="actions"></slot>
      <div v-if="$slots.extra" class="base-action-bar__right">
        <slot name="extra"></slot>
      </div>
    </div>
    <div
      v-if="hasForm"
      class="base-inline-search"
      :class="{ 'base-inline-search--expanded': expanded }"
    >
      <div class="base-inline-search__bar">
        <SearchForm>
          <template #default>
            <div class="base-inline-search__actions">
              <Button size="small" type="primary" @click="doSearch">
                查询
              </Button>
              <Button size="small" @click="doReset">重置</Button>
              <Button
                v-if="hasOverflow"
                :aria-expanded="expanded"
                class="base-inline-search__toggle"
                size="small"
                type="link"
                @click="toggleSearchExpanded"
              >
                {{ expanded ? '收起' : '展开' }}
              </Button>
            </div>
          </template>
        </SearchForm>
      </div>
      <Grid
        class="base-search-table-page__grid"
        :grid-options="effectiveGridOptions"
      >
        <template
          v-for="name in forwardedSlotNames"
          :key="name"
          #[name]="slotProps"
        >
          <slot :name="name" v-bind="slotProps ?? {}"></slot>
        </template>
      </Grid>
    </div>
    <Grid
      v-else
      class="base-search-table-page__grid"
      :grid-options="effectiveGridOptions"
    >
      <template
        v-for="name in forwardedSlotNames"
        :key="name"
        #[name]="slotProps"
      >
        <slot :name="name" v-bind="slotProps ?? {}"></slot>
      </template>
    </Grid>
  </BasePage>

  <template v-else>
    <div v-if="$slots.actions || $slots.extra" class="base-action-bar">
      <slot name="actions"></slot>
      <div v-if="$slots.extra" class="base-action-bar__right">
        <slot name="extra"></slot>
      </div>
    </div>
    <div
      v-if="hasForm"
      class="base-inline-search"
      :class="{ 'base-inline-search--expanded': expanded }"
    >
      <div class="base-inline-search__bar">
        <SearchForm>
          <template #default>
            <div class="base-inline-search__actions">
              <Button size="small" type="primary" @click="doSearch">
                查询
              </Button>
              <Button size="small" @click="doReset">重置</Button>
              <Button
                v-if="hasOverflow"
                :aria-expanded="expanded"
                class="base-inline-search__toggle"
                size="small"
                type="link"
                @click="toggleSearchExpanded"
              >
                {{ expanded ? '收起' : '展开' }}
              </Button>
            </div>
          </template>
        </SearchForm>
      </div>
      <Grid
        class="base-search-table-page__grid"
        :grid-options="effectiveGridOptions"
      >
        <template
          v-for="name in forwardedSlotNames"
          :key="name"
          #[name]="slotProps"
        >
          <slot :name="name" v-bind="slotProps ?? {}"></slot>
        </template>
      </Grid>
    </div>
    <Grid
      v-else
      class="base-search-table-page__grid"
      :grid-options="effectiveGridOptions"
    >
      <template
        v-for="name in forwardedSlotNames"
        :key="name"
        #[name]="slotProps"
      >
        <slot :name="name" v-bind="slotProps ?? {}"></slot>
      </template>
    </Grid>
  </template>
</template>
