<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { MenuTreeNode } from '#/api/system-admin';
import type { SysTenantPackage } from '#/api/tenant';

import { reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
  Tree,
} from 'ant-design-vue';

import {
  addTenantPackageApi,
  changeTenantPackageStatusApi,
  deleteTenantPackageApi,
  getTenantPackageListApi,
  getTenantPackageMenuTreeselectApi,
  updateTenantPackageApi,
} from '#/api/tenant';
import { downloadFile } from '#/utils/download';

defineOptions({ name: 'SystemTenantPackage' });

const refreshKey = ref(0);
const pageRef = ref<InstanceType<typeof BaseSearchTablePage>>();

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入套餐名称' },
      fieldName: 'packageName',
      label: '套餐名称',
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
    { field: 'packageName', title: '套餐名称', minWidth: 200 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'remark', title: '备注', minWidth: 200 },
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
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getTenantPackageListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const editOpen = ref(false);
const saving = ref(false);
const editLoading = ref(false);
const editingId = ref<null | number>(null);
const packageForm = reactive({
  packageName: '',
  remark: '',
  status: '0',
});

// ==================== 菜单权限(与角色编辑同构:check-strictly + 手动父子联动) ====================
const menuTree = ref<MenuTreeNode[]>([]);
const menuCheckedKeys = ref<number[]>([]);
const menuParentMap = new Map<number, number>();
const menuChildMap = new Map<number, number[]>();

function indexMenuTree(nodes: MenuTreeNode[], parentId?: number) {
  for (const node of nodes) {
    if (parentId !== undefined) {
      menuParentMap.set(node.id, parentId);
      const children = menuChildMap.get(parentId) ?? [];
      children.push(node.id);
      menuChildMap.set(parentId, children);
    }
    if (node.children?.length) indexMenuTree(node.children, node.id);
  }
}

function collectMenuIds(nodes: MenuTreeNode[]): number[] {
  return nodes.flatMap((node) => [
    node.id,
    ...(node.children ? collectMenuIds(node.children) : []),
  ]);
}

function onMenuCheck(keys: any) {
  const checked: (number | string)[] = Array.isArray(keys)
    ? keys
    : keys.checked;
  const next = new Set(checked.map(Number));
  const prev = new Set(menuCheckedKeys.value);
  for (const id of next) {
    if (prev.has(id)) continue;
    let parentId = menuParentMap.get(id);
    while (parentId !== undefined) {
      next.add(parentId);
      parentId = menuParentMap.get(parentId);
    }
  }
  for (const id of prev) {
    if (next.has(id)) continue;
    const stack = [...(menuChildMap.get(id) ?? [])];
    while (stack.length > 0) {
      const childId = stack.pop();
      if (childId === undefined) break;
      if (next.delete(childId)) {
        stack.push(...(menuChildMap.get(childId) ?? []));
      }
    }
  }
  menuCheckedKeys.value = [...next];
}

function checkAllMenus() {
  menuCheckedKeys.value = collectMenuIds(menuTree.value);
}

function clearMenus() {
  menuCheckedKeys.value = [];
}

async function loadMenuTree(packageId: number) {
  const tree = await getTenantPackageMenuTreeselectApi(packageId);
  menuTree.value = tree.menus;
  menuCheckedKeys.value = tree.checkedKeys;
  menuParentMap.clear();
  menuChildMap.clear();
  indexMenuTree(menuTree.value);
}

async function openCreate() {
  editingId.value = null;
  packageForm.packageName = '';
  packageForm.remark = '';
  packageForm.status = '0';
  menuCheckedKeys.value = [];
  editOpen.value = true;
  editLoading.value = true;
  try {
    await loadMenuTree(0);
  } finally {
    editLoading.value = false;
  }
}

async function openEdit(row: SysTenantPackage) {
  editingId.value = row.packageId;
  packageForm.packageName = row.packageName ?? '';
  packageForm.remark = row.remark ?? '';
  packageForm.status = row.status ?? '0';
  editOpen.value = true;
  editLoading.value = true;
  try {
    await loadMenuTree(row.packageId);
  } finally {
    editLoading.value = false;
  }
}

async function submitPackage() {
  if (!packageForm.packageName.trim()) {
    message.warning('请填写套餐名称');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      menuCheckStrictly: true,
      menuIds: [...new Set(menuCheckedKeys.value)],
      packageName: packageForm.packageName.trim(),
      remark: packageForm.remark.trim(),
      status: packageForm.status,
    };
    if (editingId.value) {
      await updateTenantPackageApi({
        packageId: editingId.value,
        ...payload,
      });
      message.success('套餐已更新,关联租户可通过「同步套餐」生效');
    } else {
      await addTenantPackageApi(payload);
      message.success('套餐已新增');
    }
    editOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function confirmDelete(row: SysTenantPackage) {
  Modal.confirm({
    content: `确认删除套餐「${row.packageName}»?已关联租户需先更换套餐`,
    okType: 'danger',
    title: '删除套餐',
    onOk: async () => {
      await deleteTenantPackageApi(row.packageId);
      message.success('套餐已删除');
      refreshKey.value++;
    },
  });
}

function confirmChangeStatus(row: SysTenantPackage) {
  const next = row.status === '0' ? '1' : '0';
  Modal.confirm({
    content: `确认${next === '0' ? '启用' : '停用'}套餐「${row.packageName}»?`,
    title: '变更状态',
    onOk: async () => {
      await changeTenantPackageStatusApi(row.packageId, next);
      message.success('状态已变更');
      refreshKey.value++;
    },
  });
}

async function exportPackages() {
  const values = (await pageRef.value?.searchFormApi.getValues()) ?? {};
  await downloadFile(
    '/system/tenant/package/export',
    `tenant_package_${Date.now()}.xlsx`,
    { method: 'POST', params: values },
  );
}
</script>

<template>
  <BaseSearchTablePage
    ref="pageRef"
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openCreate">新增套餐</Button>
      <Button @click="exportPackages">导出</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="row.status === '0' ? 'positive' : 'risk'"
        :text="row.status === '0' ? '正常' : '停用'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="confirmChangeStatus(row)">
        {{ row.status === '0' ? '停用' : '启用' }}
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
    :title="editingId ? `编辑套餐 · ${packageForm.packageName}` : '新增套餐'"
    wrap-class-name="base-modal-md"
    @ok="submitPackage"
  >
    <Spin :spinning="editLoading">
      <Form layout="vertical">
        <!-- 双栏布局(基本信息 + 菜单树),md 档豁免场景,保留自定义网格,与角色编辑同构 -->
        <div class="package-edit-grid">
          <div class="package-edit-base">
            <FormItem label="套餐名称" required>
              <Input
                v-model:value="packageForm.packageName"
                :maxlength="50"
                placeholder="请输入套餐名称"
              />
            </FormItem>
            <FormItem label="状态">
              <Select
                v-model:value="packageForm.status"
                :options="[
                  { label: '正常', value: '0' },
                  { label: '停用', value: '1' },
                ]"
              />
            </FormItem>
            <FormItem label="备注">
              <Textarea
                v-model:value="packageForm.remark"
                :maxlength="500"
                :rows="3"
                placeholder="请输入备注"
              />
            </FormItem>
          </div>
          <FormItem class="package-edit-perm" label="菜单权限">
            <div class="menu-tree-panel">
              <div class="menu-tree-toolbar">
                <span class="menu-tree-hint">勾选该套餐可用的菜单与操作</span>
                <span>
                  <!-- eslint-disable vue/html-closing-bracket-newline -- oxfmt 与该规则冲突,此写法用于消除行内空白 -->
                  <Button size="small" type="link" @click="checkAllMenus"
                    >全选</Button
                  >
                  <Button size="small" type="link" @click="clearMenus"
                    >清空</Button
                  >
                  <!-- eslint-enable vue/html-closing-bracket-newline -->
                </span>
              </div>
              <div class="menu-tree-scroll">
                <Tree
                  :checked-keys="menuCheckedKeys"
                  :field-names="{
                    children: 'children',
                    key: 'id',
                    title: 'label',
                  }"
                  :selectable="false"
                  :tree-data="menuTree as any[]"
                  :virtual="false"
                  checkable
                  check-strictly
                  default-expand-all
                  @check="onMenuCheck"
                />
              </div>
            </div>
            <div class="menu-tree-tip">
              勾选菜单或按钮时自动补全所属父级；取消父级将同时取消其下子项。
            </div>
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>

<style scoped>
.package-edit-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 0 24px;
  align-items: start;
}

.package-edit-base :deep(.ant-form-item:last-child) {
  margin-bottom: 0;
}

.package-edit-perm {
  margin-bottom: 0;
}

.menu-tree-panel {
  overflow: hidden;
  border: 1px solid var(--base-line);
  border-radius: 8px;
}

.menu-tree-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 12px;
  font-size: 12px;
  background: var(--base-neutral-50);
  border-bottom: 1px solid var(--base-line);
}

.menu-tree-hint {
  color: var(--base-muted);
}

.menu-tree-scroll {
  min-height: 320px;
  max-height: 480px;
  padding: 8px 12px;
  overflow: auto;
}

.menu-tree-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 20px;
  color: var(--base-muted);
}
</style>
