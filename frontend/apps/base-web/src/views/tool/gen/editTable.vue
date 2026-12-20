<script lang="ts" setup>
import type { SysDictType } from '#/api/system-admin';
import type { GenTable, GenTableColumn } from '#/api/tool/gen';

import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { BasePage } from '@base/ui-kit';
import {
  Button,
  Checkbox,
  Form,
  FormItem,
  Input,
  message,
  RadioButton,
  RadioGroup,
  Select,
  Spin,
  Table,
  TabPane,
  Tabs,
  Textarea,
  TreeSelect,
} from 'ant-design-vue';

import {
  getDictTypeOptionselectApi,
  getMenuTreeselectApi,
} from '#/api/system-admin';
import {
  getGenColumnsApi,
  getGenDetailApi,
  updateGenTableApi,
} from '#/api/tool/gen';

defineOptions({ name: 'ToolGenEditTable' });

const route = useRoute();
const router = useRouter();
const tableId = route.params.tableId as string;

const loading = ref(false);
const saving = ref(false);
const activeTab = ref('basic');
const info = ref<GenTable>({} as GenTable);
const columns = ref<GenTableColumn[]>([]);
const allTables = ref<GenTable[]>([]);
const dictTypes = ref<SysDictType[]>([]);
const menuTree = ref<any[]>([]);
const subColumns = ref<GenTableColumn[]>([]);

/** 树/父菜单等扩展配置,提交时写入 params(后端序列化为 options) */
const params = ref<Record<string, any>>({});

const javaTypeOptions = [
  'Long',
  'String',
  'Integer',
  'Double',
  'BigDecimal',
  'Date',
  'Boolean',
].map((v) => ({ label: v, value: v }));

const queryTypeOptions = [
  'EQ',
  'NE',
  'GT',
  'GTE',
  'LT',
  'LTE',
  'LIKE',
  'BETWEEN',
].map((v) => ({ label: v, value: v }));

const htmlTypeOptions = [
  { label: '文本框', value: 'input' },
  { label: '文本域', value: 'textarea' },
  { label: '下拉框', value: 'select' },
  { label: '单选框', value: 'radio' },
  { label: '复选框', value: 'checkbox' },
  { label: '日期控件', value: 'datetime' },
  { label: '图片上传', value: 'image' },
  { label: '文件上传', value: 'upload' },
];

const columnNameOptions = computed(() =>
  columns.value.map((c) => ({ label: c.columnName, value: c.columnName })),
);

const dictTypeOptions = computed(() =>
  dictTypes.value.map((d) => ({ label: d.dictName, value: d.dictType })),
);

const subTableOptions = computed(() =>
  allTables.value
    .filter((t) => t.tableName !== info.value.tableName)
    .map((t) => ({
      label: `${t.tableName}(${t.tableComment ?? ''})`,
      value: t.tableName,
    })),
);

const subColumnOptions = computed(() =>
  subColumns.value.map((c) => ({ label: c.columnName, value: c.columnName })),
);

async function loadSubColumns(tableName?: string) {
  subColumns.value = [];
  if (!tableName) return;
  const target = allTables.value.find((t) => t.tableName === tableName);
  if (!target) return;
  subColumns.value = await getGenColumnsApi(target.tableId);
}

onMounted(async () => {
  loading.value = true;
  try {
    const [detail, dicts, menus] = await Promise.all([
      getGenDetailApi(tableId),
      getDictTypeOptionselectApi(),
      getMenuTreeselectApi(),
    ]);
    info.value = detail.info;
    columns.value = detail.rows;
    allTables.value = detail.tables;
    dictTypes.value = dicts;
    menuTree.value = menus;
    try {
      params.value = detail.info.options ? JSON.parse(detail.info.options) : {};
    } catch {
      params.value = {};
    }
    if (info.value.tplCategory === 'sub' && info.value.subTableName) {
      await loadSubColumns(info.value.subTableName);
    }
  } finally {
    loading.value = false;
  }
});

const fieldColumns = [
  {
    dataIndex: 'columnName',
    title: '字段列名',
    width: 150,
    fixed: 'left' as const,
  },
  { dataIndex: 'columnComment', title: '字段描述', width: 160 },
  { dataIndex: 'columnType', title: '物理类型', width: 120 },
  { dataIndex: 'javaType', title: 'Java类型', width: 130 },
  { dataIndex: 'javaField', title: 'Java属性', width: 150 },
  { dataIndex: 'isPk', title: '主键', width: 60, align: 'center' as const },
  {
    dataIndex: 'isIncrement',
    title: '自增',
    width: 60,
    align: 'center' as const,
  },
  {
    dataIndex: 'isRequired',
    title: '必填',
    width: 60,
    align: 'center' as const,
  },
  { dataIndex: 'isInsert', title: '插入', width: 60, align: 'center' as const },
  { dataIndex: 'isEdit', title: '编辑', width: 60, align: 'center' as const },
  { dataIndex: 'isList', title: '列表', width: 60, align: 'center' as const },
  { dataIndex: 'isQuery', title: '查询', width: 60, align: 'center' as const },
  { dataIndex: 'queryType', title: '查询方式', width: 120 },
  { dataIndex: 'htmlType', title: '显示类型', width: 130 },
  { dataIndex: 'dictType', title: '字典类型', width: 160 },
];

const flagKeys = [
  'isPk',
  'isIncrement',
  'isRequired',
  'isInsert',
  'isEdit',
  'isList',
  'isQuery',
] as const;

function flagValue(row: GenTableColumn, key: (typeof flagKeys)[number]) {
  return row[key] === '1';
}

function setFlag(
  row: GenTableColumn,
  key: (typeof flagKeys)[number],
  checked: boolean,
) {
  row[key] = checked ? '1' : '0';
}

async function submit() {
  const required: [keyof GenTable, string][] = [
    ['tableComment', '表描述'],
    ['className', '实体类名称'],
    ['packageName', '生成包路径'],
    ['moduleName', '生成模块名'],
    ['businessName', '生成业务名'],
    ['functionName', '生成功能名'],
    ['functionAuthor', '作者'],
  ];
  for (const [key, label] of required) {
    if (!String(info.value[key] ?? '').trim()) {
      message.warning(`请填写${label}`);
      activeTab.value =
        key === 'tableComment' ||
        key === 'className' ||
        key === 'functionName' ||
        key === 'functionAuthor'
          ? 'basic'
          : 'gen';
      return;
    }
  }
  if (
    info.value.tplCategory === 'tree' &&
    (!params.value.treeCode ||
      !params.value.treeParentCode ||
      !params.value.treeName)
  ) {
    message.warning('树模板需要选择树编码、树父编码与树名称字段');
    activeTab.value = 'gen';
    return;
  }
  if (info.value.tplCategory === 'sub' && !info.value.subTableName) {
    message.warning('主子表模板需要选择子表');
    activeTab.value = 'gen';
    return;
  }
  saving.value = true;
  try {
    await updateGenTableApi({
      ...info.value,
      columns: columns.value,
      params: {
        treeCode: params.value.treeCode,
        treeParentCode: params.value.treeParentCode,
        treeName: params.value.treeName,
        parentMenuId: params.value.parentMenuId,
      },
    });
    message.success('生成配置已保存');
    router.push('/tool/gen');
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button :loading="saving" type="primary" @click="submit">提交</Button>
      <Button @click="router.push('/tool/gen')">返回</Button>
      <span class="base-action-bar__tip">
        {{ info.tableName }} · {{ info.tableComment }}
      </span>
    </div>

    <Spin :spinning="loading" wrapper-class-name="h-full gen-edit-spin">
      <div class="base-tabs-card">
        <Tabs v-model:active-key="activeTab">
          <TabPane key="basic" tab="基本信息">
            <Form layout="vertical">
              <div class="base-form-grid-4">
                <FormItem label="表名称">
                  <Input :value="info.tableName" disabled />
                </FormItem>
                <FormItem label="表描述" required>
                  <Input
                    v-model:value="info.tableComment"
                    :maxlength="200"
                    placeholder="请输入表描述"
                  />
                </FormItem>
                <FormItem label="实体类名称" required>
                  <Input
                    v-model:value="info.className"
                    :maxlength="100"
                    placeholder="请输入实体类名称"
                  />
                </FormItem>
                <FormItem label="作者" required>
                  <Input
                    v-model:value="info.functionAuthor"
                    :maxlength="50"
                    placeholder="请输入作者"
                  />
                </FormItem>
                <FormItem class="base-col-span-full" label="备注">
                  <Textarea
                    v-model:value="info.remark"
                    :maxlength="500"
                    :rows="3"
                    placeholder="请输入备注"
                  />
                </FormItem>
              </div>
            </Form>
          </TabPane>

          <TabPane key="fields" tab="字段信息">
            <div class="gen-fields">
              <Table
                :columns="fieldColumns"
                :data-source="columns"
                :pagination="false"
                row-key="columnId"
                :scroll="{ x: 1700 }"
                size="small"
              >
                <template #bodyCell="{ column, record }">
                  <template v-if="column.dataIndex === 'columnComment'">
                    <Input
                      v-model:value="record.columnComment"
                      :maxlength="200"
                      size="small"
                    />
                  </template>
                  <template v-else-if="column.dataIndex === 'javaType'">
                    <Select
                      v-model:value="record.javaType"
                      :options="javaTypeOptions"
                      size="small"
                    />
                  </template>
                  <template v-else-if="column.dataIndex === 'javaField'">
                    <Input
                      v-model:value="record.javaField"
                      :maxlength="100"
                      size="small"
                    />
                  </template>
                  <template
                    v-else-if="flagKeys.includes(column.dataIndex as any)"
                  >
                    <Checkbox
                      :checked="flagValue(record, column.dataIndex as any)"
                      :disabled="column.dataIndex === 'isPk'"
                      @change="
                        (e: any) =>
                          setFlag(
                            record,
                            column.dataIndex as any,
                            e.target.checked,
                          )
                      "
                    />
                  </template>
                  <template v-else-if="column.dataIndex === 'queryType'">
                    <Select
                      v-model:value="record.queryType"
                      :options="queryTypeOptions"
                      size="small"
                    />
                  </template>
                  <template v-else-if="column.dataIndex === 'htmlType'">
                    <Select
                      v-model:value="record.htmlType"
                      :options="htmlTypeOptions"
                      size="small"
                    />
                  </template>
                  <template v-else-if="column.dataIndex === 'dictType'">
                    <Select
                      v-model:value="record.dictType"
                      allow-clear
                      :options="dictTypeOptions"
                      option-filter-prop="label"
                      placeholder="请选择字典"
                      show-search
                      size="small"
                    />
                  </template>
                </template>
              </Table>
            </div>
          </TabPane>

          <TabPane key="gen" tab="生成信息">
            <Form layout="vertical">
              <div class="base-form-grid-4">
                <FormItem class="base-col-span-2" label="生成模板">
                  <RadioGroup v-model:value="info.tplCategory">
                    <RadioButton value="crud">单表(增删改查)</RadioButton>
                    <RadioButton value="tree">树表(增删改查)</RadioButton>
                    <RadioButton value="sub">主子表(增删改查)</RadioButton>
                  </RadioGroup>
                </FormItem>
                <FormItem label="生成包路径" required>
                  <Input
                    v-model:value="info.packageName"
                    :maxlength="100"
                    placeholder="如 org.dromara.system"
                  />
                </FormItem>
                <FormItem label="生成模块名" required>
                  <Input
                    v-model:value="info.moduleName"
                    :maxlength="30"
                    placeholder="如 system"
                  />
                </FormItem>
                <FormItem label="生成业务名" required>
                  <Input
                    v-model:value="info.businessName"
                    :maxlength="50"
                    placeholder="如 user"
                  />
                </FormItem>
                <FormItem label="生成功能名" required>
                  <Input
                    v-model:value="info.functionName"
                    :maxlength="50"
                    placeholder="如 用户"
                  />
                </FormItem>
                <FormItem class="base-col-span-2" label="上级菜单">
                  <TreeSelect
                    v-model:value="params.parentMenuId"
                    allow-clear
                    :field-names="{
                      label: 'label',
                      value: 'id',
                      children: 'children',
                    }"
                    placeholder="请选择生成菜单挂载的上级菜单"
                    show-search
                    :tree-data="menuTree"
                    tree-node-filter-prop="label"
                  />
                </FormItem>

                <template v-if="info.tplCategory === 'tree'">
                  <FormItem label="树编码字段" required>
                    <Select
                      v-model:value="params.treeCode"
                      :options="columnNameOptions"
                      placeholder="请选择树编码字段"
                    />
                  </FormItem>
                  <FormItem label="树父编码字段" required>
                    <Select
                      v-model:value="params.treeParentCode"
                      :options="columnNameOptions"
                      placeholder="请选择树父编码字段"
                    />
                  </FormItem>
                  <FormItem label="树名称字段" required>
                    <Select
                      v-model:value="params.treeName"
                      :options="columnNameOptions"
                      placeholder="请选择树名称字段"
                    />
                  </FormItem>
                </template>

                <template v-if="info.tplCategory === 'sub'">
                  <FormItem label="子表名称" required>
                    <Select
                      v-model:value="info.subTableName"
                      :options="subTableOptions"
                      option-filter-prop="label"
                      placeholder="请选择子表"
                      show-search
                      @change="(v: any) => loadSubColumns(v)"
                    />
                  </FormItem>
                  <FormItem label="子表外键">
                    <Select
                      v-model:value="info.subTableFkName"
                      :options="subColumnOptions"
                      placeholder="请选择子表关联外键"
                    />
                  </FormItem>
                </template>
              </div>
            </Form>
          </TabPane>
        </Tabs>
      </div>
    </Spin>
  </BasePage>
</template>

<style scoped>
.gen-edit-spin {
  flex: 1 1 0;
  min-height: 0;
}

.gen-edit-spin :deep(.ant-spin-container) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.gen-fields {
  flex: 1 1 0;
  min-height: 0;
  overflow: auto;
  scrollbar-color: var(--base-primary-200) transparent;
  scrollbar-width: thin;
}
</style>
