<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { TestTree } from '#/api/demo';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  TreeSelect,
} from 'ant-design-vue';

import {
  addTestTreeApi,
  deleteTestTreeApi,
  getTestTreeDetailApi,
  getTestTreeListApi,
  updateTestTreeApi,
} from '#/api/demo';
import { getDeptListApi, getUserOptionselectApi } from '#/api/system';
import { downloadFile } from '#/utils/download';
import { listToTree } from '#/utils/tree';

defineOptions({ name: 'DemoTree' });

const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);
const deptTree = ref<any[]>([]);
const userOptions = ref<{ label: string; value: number }[]>([]);
const allNodes = ref<TestTree[]>([]);
const expanded = ref(true);

const parentTreeData = computed(() => [
  {
    children: listToTree(allNodes.value, 'id', 'parentId'),
    id: 0,
    treeName: '根节点',
  },
]);

async function loadOptions() {
  const [depts, users, nodes] = await Promise.all([
    getDeptListApi(),
    getUserOptionselectApi(),
    getTestTreeListApi(),
  ]);
  deptTree.value = listToTree(depts, 'deptId', 'parentId');
  userOptions.value = users.map((u) => ({
    label: `${u.nickName}(${u.userName})`,
    value: u.userId,
  }));
  allNodes.value = nodes;
}

onMounted(loadOptions);

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入树节点名' },
      fieldName: 'treeName',
      label: '树节点名',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { field: 'treeName', title: '树节点名', minWidth: 220, treeNode: true },
    { field: 'id', title: '节点ID', width: 180 },
    { field: 'parentId', title: '父节点ID', width: 180 },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 180,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: { enabled: false },
  proxyConfig: {
    ajax: {
      query: async (_params, formValues) => {
        const items = await getTestTreeListApi(formValues ?? {});
        return { items, total: items.length };
      },
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
  treeConfig: {
    expandAll: true,
    parentField: 'parentId',
    rowField: 'id',
    transform: true,
  },
};

function toggleExpand() {
  expanded.value = !expanded.value;
  tablePageRef.value?.gridApi?.grid?.setAllTreeExpand(expanded.value);
}

function confirmDelete(row: TestTree) {
  const hasChildren = allNodes.value.some((n) => n.parentId === row.id);
  if (hasChildren) {
    message.warning('该节点存在子节点,请先删除子节点');
    return;
  }
  Modal.confirm({
    content: `确认删除节点「${row.treeName}」?`,
    okType: 'danger',
    title: '删除树节点',
    onOk: async () => {
      await deleteTestTreeApi([row.id]);
      message.success('节点已删除');
      await loadOptions();
      refreshKey.value++;
    },
  });
}

async function exportList() {
  const values = (await tablePageRef.value?.searchFormApi?.getValues()) ?? {};
  await downloadFile('/demo/tree/export', '测试树表.xlsx', {
    params: { treeName: values.treeName || undefined },
  });
  message.success('导出已开始下载');
}

/* ===== 新增/编辑弹窗(sm 档,4 字段 1 列) ===== */
const editOpen = ref(false);
const editLoading = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const form = reactive({
  deptId: undefined as number | undefined,
  parentId: 0 as number,
  treeName: '',
  userId: undefined as number | undefined,
});

const editTitle = computed(() =>
  editingId.value ? '编辑树节点' : '新增树节点',
);

function openAdd(parentId = 0) {
  editingId.value = null;
  Object.assign(form, {
    deptId: undefined,
    parentId,
    treeName: '',
    userId: undefined,
  });
  editOpen.value = true;
}

async function openEdit(row: TestTree) {
  editingId.value = row.id;
  editOpen.value = true;
  editLoading.value = true;
  try {
    const detail = await getTestTreeDetailApi(row.id);
    Object.assign(form, {
      deptId: detail?.deptId,
      parentId: detail?.parentId ?? 0,
      treeName: detail?.treeName ?? '',
      userId: detail?.userId,
    });
  } finally {
    editLoading.value = false;
  }
}

async function submitEdit() {
  if (!form.treeName.trim()) {
    message.warning('请填写树节点名');
    return;
  }
  if (!form.deptId || !form.userId) {
    message.warning('请选择部门与用户');
    return;
  }
  if (editingId.value && form.parentId === editingId.value) {
    message.warning('父节点不能选择自身');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      deptId: form.deptId,
      parentId: form.parentId,
      treeName: form.treeName.trim(),
      userId: form.userId,
    };
    if (editingId.value) {
      await updateTestTreeApi({ ...payload, id: editingId.value });
      message.success('节点已更新');
    } else {
      await addTestTreeApi(payload);
      message.success('节点已新增');
    }
    editOpen.value = false;
    await loadOptions();
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openAdd(0)">新增</Button>
      <Button @click="toggleExpand">
        {{ expanded ? '折叠全部' : '展开全部' }}
      </Button>
      <Button @click="exportList">导出</Button>
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="openAdd(row.id)">
        新增子项
      </Button>
      <Button danger size="small" type="link" @click="confirmDelete(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editTitle"
    wrap-class-name="base-modal-sm"
    @ok="submitEdit"
  >
    <Spin :spinning="editLoading">
      <Form layout="vertical">
        <div class="base-form-grid-1">
          <FormItem label="父节点">
            <TreeSelect
              v-model:value="form.parentId"
              :field-names="{
                label: 'treeName',
                value: 'id',
                children: 'children',
              }"
              placeholder="请选择父节点"
              :tree-data="parentTreeData"
              tree-default-expand-all
            />
          </FormItem>
          <FormItem label="树节点名" required>
            <Input
              v-model:value="form.treeName"
              :maxlength="100"
              placeholder="请输入树节点名"
            />
          </FormItem>
          <FormItem label="归属部门" required>
            <TreeSelect
              v-model:value="form.deptId"
              allow-clear
              :field-names="{
                label: 'deptName',
                value: 'deptId',
                children: 'children',
              }"
              placeholder="请选择归属部门"
              show-search
              :tree-data="deptTree"
              tree-node-filter-prop="deptName"
            />
          </FormItem>
          <FormItem label="用户" required>
            <Select
              v-model:value="form.userId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="请选择用户"
              show-search
            />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>
