<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { GenTable } from '#/api/tool/gen';

import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage } from '@base/ui-kit';
import {
  Button,
  Empty,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Table,
  TabPane,
  Tabs,
} from 'ant-design-vue';

import {
  deleteGenTableApi,
  getDbTableListApi,
  getGenDataNamesApi,
  getGenListApi,
  importGenTableApi,
  previewGenApi,
  synchDbApi,
} from '#/api/tool/gen';
import { downloadFile } from '#/utils/download';

defineOptions({ name: 'ToolGen' });

const router = useRouter();
const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入表名称' },
      fieldName: 'tableName',
      label: '表名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入表描述' },
      fieldName: 'tableComment',
      label: '表描述',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'tableName', title: '表名称', minWidth: 160 },
    { field: 'tableComment', title: '表描述', minWidth: 160 },
    { field: 'className', title: '实体类', minWidth: 160 },
    { field: 'dataName', title: '数据源', width: 100 },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 280,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getGenListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function selectedRows(): GenTable[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as GenTable[];
}

function confirmDelete(rows: GenTable[]) {
  if (rows.length === 0) {
    message.warning('请先勾选要删除的表');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 张表的生成配置?`,
    okType: 'danger',
    title: '删除生成配置',
    onOk: async () => {
      await deleteGenTableApi(rows.map((r) => r.tableId));
      message.success('生成配置已删除');
      refreshKey.value++;
    },
  });
}

function confirmSynchDb(row: GenTable) {
  Modal.confirm({
    content: `确认将「${row.tableName}」的字段结构与数据库同步?已自定义的字段配置可能被覆盖。`,
    title: '同步数据库',
    onOk: async () => {
      await synchDbApi(row.tableId);
      message.success('同步成功');
      refreshKey.value++;
    },
  });
}

async function generate(row: GenTable) {
  await downloadFile(
    `/tool/gen/download/${row.tableId}`,
    `${row.tableName}.zip`,
  );
  message.success('代码已生成并开始下载');
}

async function batchGenerate() {
  const rows = selectedRows();
  if (rows.length === 0) {
    message.warning('请先勾选要生成的表');
    return;
  }
  await downloadFile('/tool/gen/batchGenCode', 'ruoyi.zip', {
    params: { tableIdStr: rows.map((r) => r.tableId).join(',') },
  });
  message.success('代码已生成并开始下载');
}

/* ===== 导入表弹窗 ===== */
const importOpen = ref(false);
const importLoading = ref(false);
const importSaving = ref(false);
const dataNames = ref<string[]>([]);
const importQuery = reactive({
  dataName: 'master',
  pageNum: 1,
  pageSize: 10,
  tableName: '',
});
const dbRows = ref<GenTable[]>([]);
const dbTotal = ref(0);
const importSelected = ref<string[]>([]);

const dbColumns = [
  { dataIndex: 'tableName', title: '表名称' },
  { dataIndex: 'tableComment', title: '表描述' },
  { dataIndex: 'createTime', title: '创建时间', width: 170 },
  { dataIndex: 'updateTime', title: '更新时间', width: 170 },
];

async function loadDbTables() {
  importLoading.value = true;
  try {
    const res = await getDbTableListApi(
      { currentPage: importQuery.pageNum, pageSize: importQuery.pageSize },
      { dataName: importQuery.dataName, tableName: importQuery.tableName },
    );
    dbRows.value = res.items;
    dbTotal.value = res.total;
  } finally {
    importLoading.value = false;
  }
}

async function openImport() {
  importOpen.value = true;
  importSelected.value = [];
  importQuery.pageNum = 1;
  importQuery.tableName = '';
  if (dataNames.value.length === 0) {
    dataNames.value = await getGenDataNamesApi();
    const [firstDataName] = dataNames.value;
    if (firstDataName) importQuery.dataName = firstDataName;
  }
  await loadDbTables();
}

async function submitImport() {
  if (importSelected.value.length === 0) {
    message.warning('请先勾选要导入的表');
    return;
  }
  importSaving.value = true;
  try {
    await importGenTableApi(importSelected.value, importQuery.dataName);
    message.success(`已导入 ${importSelected.value.length} 张表`);
    importOpen.value = false;
    refreshKey.value++;
  } finally {
    importSaving.value = false;
  }
}

/* ===== 预览弹窗 ===== */
const previewOpen = ref(false);
const previewLoading = ref(false);
const previewTitle = ref('');
const previewFiles = ref<{ code: string; key: string; label: string }[]>([]);
const previewActive = ref('');

async function openPreview(row: GenTable) {
  previewOpen.value = true;
  previewLoading.value = true;
  previewTitle.value = row.tableName ?? '';
  previewFiles.value = [];
  try {
    const data = await previewGenApi(row.tableId);
    previewFiles.value = Object.entries(data).map(([key, code]) => ({
      code,
      key,
      label: key.split('/').pop() ?? key,
    }));
    previewActive.value = previewFiles.value[0]?.key ?? '';
  } finally {
    previewLoading.value = false;
  }
}

const dataNameOptions = computed(() =>
  dataNames.value.map((n) => ({ label: n, value: n })),
);
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openImport">导入表</Button>
      <Button @click="batchGenerate">批量生成</Button>
      <Button danger @click="confirmDelete(selectedRows())">批量删除</Button>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openPreview(row)">预览</Button>
      <Button
        size="small"
        type="link"
        @click="router.push(`/tool/gen-edit/index/${row.tableId}`)"
      >
        编辑
      </Button>
      <Button size="small" type="link" @click="confirmSynchDb(row)">
        同步
      </Button>
      <Button size="small" type="link" @click="generate(row)">生成</Button>
      <Button danger size="small" type="link" @click="confirmDelete([row])">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="importOpen"
    :confirm-loading="importSaving"
    ok-text="导入"
    title="导入表结构"
    wrap-class-name="base-modal-lg"
    @ok="submitImport"
  >
    <div class="import-filter">
      <Select
        v-model:value="importQuery.dataName"
        :options="dataNameOptions"
        style="width: 160px"
        @change="
          importQuery.pageNum = 1;
          loadDbTables();
        "
      />
      <Input
        v-model:value="importQuery.tableName"
        allow-clear
        placeholder="请输入表名称"
        style="width: 220px"
        @press-enter="
          importQuery.pageNum = 1;
          loadDbTables();
        "
      />
      <Button
        type="primary"
        @click="
          importQuery.pageNum = 1;
          loadDbTables();
        "
      >
        查询
      </Button>
    </div>
    <Spin :spinning="importLoading">
      <Table
        :columns="dbColumns"
        :data-source="dbRows"
        :pagination="{
          current: importQuery.pageNum,
          pageSize: importQuery.pageSize,
          total: dbTotal,
          showSizeChanger: true,
          showTotal: (total: number) => `共 ${total} 张表`,
          onChange: (p: number, s: number) => {
            importQuery.pageNum = p;
            importQuery.pageSize = s;
            loadDbTables();
          },
        }"
        :row-selection="{
          selectedRowKeys: importSelected,
          onChange: (keys: any[]) => (importSelected = keys.map(String)),
        }"
        row-key="tableName"
        size="middle"
      />
    </Spin>
  </Modal>

  <Modal
    v-model:open="previewOpen"
    :footer="null"
    :title="`代码预览 · ${previewTitle}`"
    wrap-class-name="base-modal-lg"
  >
    <Spin :spinning="previewLoading">
      <Empty
        v-if="!previewLoading && previewFiles.length === 0"
        description="暂无可预览的代码"
      />
      <Tabs
        v-else
        v-model:active-key="previewActive"
        class="gen-preview"
        tab-position="left"
      >
        <TabPane v-for="file in previewFiles" :key="file.key" :tab="file.label">
          <pre class="gen-preview__code">{{ file.code }}</pre>
        </TabPane>
      </Tabs>
    </Spin>
  </Modal>
</template>

<style scoped>
.import-filter {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 12px;
}

.gen-preview {
  height: 100%;
}

.gen-preview :deep(.ant-tabs-content) {
  height: 100%;
}

.gen-preview__code {
  height: 100%;
  max-height: calc(80vh - 140px);
  padding: 12px 16px;
  margin: 0;
  overflow: auto;
  font-family: 'Cascadia Code', Consolas, Menlo, monospace;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--base-ink);
  tab-size: 4;
  scrollbar-color: var(--base-primary-200) transparent;
  scrollbar-width: thin;
  background: var(--base-neutral-50);
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}
</style>
