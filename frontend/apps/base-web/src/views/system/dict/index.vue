<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysDictData, SysDictType } from '#/api/system-admin';

import { reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  addDictDataApi,
  addDictTypeApi,
  deleteDictDataApi,
  deleteDictTypeApi,
  getDictDataListApi,
  getDictTypeListApi,
  updateDictDataApi,
  updateDictTypeApi,
} from '#/api/system-admin';

defineOptions({ name: 'SystemDict' });

const refreshKey = ref(0);
const saving = ref(false);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入字典名称' },
      fieldName: 'dictName',
      label: '字典名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入字典类型' },
      fieldName: 'dictType',
      label: '字典类型',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '正常', value: '0' },
          { label: '停用', value: '1' },
        ],
        placeholder: '请选择状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'dictName', minWidth: 160, title: '字典名称' },
    { field: 'dictType', minWidth: 220, title: '字典类型' },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    { field: 'remark', minWidth: 160, title: '备注' },
    { field: 'createTime', title: '创建时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 190 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getDictTypeListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const typeModalOpen = ref(false);
const editingTypeId = ref<null | number>(null);

function blankTypeForm() {
  return { dictName: '', dictType: '', status: '0', remark: '' };
}

const typeForm = reactive(blankTypeForm());

function openCreateType() {
  editingTypeId.value = null;
  Object.assign(typeForm, blankTypeForm());
  typeModalOpen.value = true;
}

function openEditType(row: SysDictType) {
  editingTypeId.value = row.dictId;
  Object.assign(typeForm, {
    dictName: row.dictName ?? '',
    dictType: row.dictType,
    status: row.status || '0',
    remark: row.remark ?? '',
  });
  typeModalOpen.value = true;
}

async function saveType() {
  if (!typeForm.dictName.trim() || !typeForm.dictType.trim()) {
    message.warning('请填写字典名称和字典类型');
    return;
  }
  if (!/^[a-z][a-z0-9_]*$/.test(typeForm.dictType.trim())) {
    message.warning('字典类型需以小写字母开头,只能包含小写字母、数字和下划线');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      dictName: typeForm.dictName.trim(),
      dictType: typeForm.dictType.trim(),
      status: typeForm.status,
      remark: typeForm.remark,
      ...(editingTypeId.value ? { dictId: editingTypeId.value } : {}),
    };
    await (editingTypeId.value
      ? updateDictTypeApi(payload)
      : addDictTypeApi(payload));
    message.success('保存成功');
    typeModalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function removeType(row: SysDictType) {
  Modal.confirm({
    content: `确认删除字典「${row.dictName}」?其下字典数据将一并删除`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteDictTypeApi(row.dictId);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除字典',
  });
}

const dataListOpen = ref(false);
const currentType = ref<SysDictType>();
const dataLoading = ref(false);
const dataRows = ref<SysDictData[]>([]);

async function loadDictData() {
  if (!currentType.value) {
    return;
  }
  dataLoading.value = true;
  try {
    const { items } = await getDictDataListApi(
      { currentPage: 1, pageSize: 500 },
      { dictType: currentType.value.dictType },
    );
    dataRows.value = items;
  } finally {
    dataLoading.value = false;
  }
}

function openData(row: SysDictType) {
  currentType.value = row;
  dataRows.value = [];
  dataListOpen.value = true;
  loadDictData();
}

const dataColumns = [
  { dataIndex: 'dictLabel', key: 'dictLabel', title: '字典标签', width: 160 },
  { dataIndex: 'dictValue', key: 'dictValue', title: '字典键值', width: 140 },
  { dataIndex: 'dictSort', key: 'dictSort', title: '排序', width: 70 },
  { key: 'status', title: '状态', width: 90 },
  { key: 'action', title: '操作', width: 130 },
];

const dataModalOpen = ref(false);
const editingCode = ref<null | number>(null);

function blankDataForm() {
  return {
    dictLabel: '',
    dictValue: '',
    dictSort: 0,
    status: '0',
    remark: '',
  };
}

const dataForm = reactive(blankDataForm());

function openCreateData() {
  editingCode.value = null;
  Object.assign(dataForm, blankDataForm(), {
    dictSort: dataRows.value.length,
  });
  dataModalOpen.value = true;
}

function openEditData(row: SysDictData) {
  editingCode.value = row.dictCode;
  Object.assign(dataForm, {
    dictLabel: row.dictLabel,
    dictValue: row.dictValue,
    dictSort: row.dictSort ?? 0,
    status: row.status || '0',
    remark: row.remark ?? '',
  });
  dataModalOpen.value = true;
}

async function saveData() {
  if (!dataForm.dictLabel.trim() || !dataForm.dictValue.trim()) {
    message.warning('请填写字典标签和字典键值');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      dictType: currentType.value?.dictType,
      dictLabel: dataForm.dictLabel.trim(),
      dictValue: dataForm.dictValue.trim(),
      dictSort: dataForm.dictSort,
      status: dataForm.status,
      remark: dataForm.remark,
      ...(editingCode.value ? { dictCode: editingCode.value } : {}),
    };
    await (editingCode.value
      ? updateDictDataApi(payload)
      : addDictDataApi(payload));
    message.success('保存成功');
    dataModalOpen.value = false;
    await loadDictData();
  } finally {
    saving.value = false;
  }
}

function removeData(row: SysDictData) {
  Modal.confirm({
    content: `确认删除字典数据「${row.dictLabel}」?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteDictDataApi(row.dictCode);
      message.success('已删除');
      await loadDictData();
    },
    title: '删除字典数据',
  });
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openCreateType">新增字典</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.status === '0' ? '正常' : '停用'"
        :tone="row.status === '0' ? 'green' : undefined"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openData(row)">数据</Button>
      <Button size="small" type="link" @click="openEditType(row)">编辑</Button>
      <Button danger size="small" type="link" @click="removeType(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="typeModalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingTypeId ? '编辑字典' : '新增字典'"
    wrap-class-name="base-modal-sm"
    @ok="saveType"
  >
    <Form layout="vertical">
      <FormItem label="字典名称" required>
        <Input v-model:value="typeForm.dictName" placeholder="如:用户性别" />
      </FormItem>
      <FormItem label="字典类型" required>
        <Input
          v-model:value="typeForm.dictType"
          placeholder="如:sys_user_sex"
        />
      </FormItem>
      <FormItem label="状态">
        <Select
          v-model:value="typeForm.status"
          :options="[
            { label: '正常', value: '0' },
            { label: '停用', value: '1' },
          ]"
        />
      </FormItem>
      <FormItem label="备注">
        <Textarea v-model:value="typeForm.remark" :rows="3" />
      </FormItem>
    </Form>
  </Modal>

  <Modal
    v-model:open="dataListOpen"
    :footer="null"
    :title="`字典数据 - ${currentType?.dictName ?? ''}`"
    wrap-class-name="base-modal-lg"
  >
    <div class="mb-3 flex items-center justify-between">
      <span class="text-sm text-gray-500">
        字典类型:{{ currentType?.dictType }}
      </span>
      <Button type="primary" @click="openCreateData">新增数据</Button>
    </div>
    <Table
      :columns="dataColumns"
      :data-source="dataRows"
      :loading="dataLoading"
      :pagination="false"
      :row-key="(row: SysDictData) => row.dictCode"
      size="small"
      :scroll="{ y: 460 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'status'">
          <BaseStatusTag
            :text="record.status === '0' ? '正常' : '停用'"
            :tone="record.status === '0' ? 'green' : undefined"
          />
        </template>
        <template v-else-if="column.key === 'action'">
          <Button
            size="small"
            type="link"
            @click="openEditData(record as SysDictData)"
          >
            编辑
          </Button>
          <Button
            danger
            size="small"
            type="link"
            @click="removeData(record as SysDictData)"
          >
            删除
          </Button>
        </template>
      </template>
    </Table>
  </Modal>

  <Modal
    v-model:open="dataModalOpen"
    :confirm-loading="saving"
    :title="editingCode ? '编辑字典数据' : '新增字典数据'"
    wrap-class-name="base-modal-sm"
    @ok="saveData"
  >
    <Form layout="vertical" class="mt-4">
      <div class="base-form-grid-1">
        <FormItem label="字典标签" required>
          <Input v-model:value="dataForm.dictLabel" placeholder="如:男" />
        </FormItem>
        <FormItem label="字典键值" required>
          <Input v-model:value="dataForm.dictValue" placeholder="如:0" />
        </FormItem>
        <FormItem label="排序">
          <InputNumber v-model:value="dataForm.dictSort" :min="0" />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="dataForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
      </div>
      <FormItem label="备注">
        <Textarea v-model:value="dataForm.remark" :rows="2" />
      </FormItem>
    </Form>
  </Modal>
</template>
