<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { MenuAuthUser, MenuTreeNode, SysMenu } from '#/api/system-admin';

import { computed, onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Radio,
  Select,
  Spin,
  Table,
  TreeSelect,
} from 'ant-design-vue';

import {
  addMenuApi,
  deleteMenuApi,
  deleteMenuBatchApi,
  getMenuAuthRoleApi,
  getMenuAuthUsersApi,
  getMenuListApi,
  getMenuTreeselectApi,
  updateMenuApi,
  updateMenuAuthRoleApi,
} from '#/api/system-admin';

defineOptions({ name: 'SystemMenu' });

interface TreeOption {
  children?: TreeOption[];
  disabled?: boolean;
  id: number;
  label: string;
}

const tablePageRef = ref();
const refreshKey = ref(0);
const menuTree = ref<MenuTreeNode[]>([]);
const saving = ref(false);

function getSelectedMenus(): SysMenu[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as SysMenu[];
}

function confirmBatchDeleteMenu() {
  const rows = getSelectedMenus();
  if (rows.length === 0) {
    message.warning('请先勾选要删除的菜单');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 个菜单?勾选的子菜单将一并删除,未勾选的子菜单或已分配角色的菜单会导致删除失败`,
    okType: 'danger',
    title: '批量删除菜单',
    onOk: async () => {
      await deleteMenuBatchApi(rows.map((r) => r.menuId));
      message.success('选中的菜单已删除');
      await loadMenuTree();
      refreshKey.value++;
    },
  });
}

async function loadMenuTree() {
  menuTree.value = await getMenuTreeselectApi();
}

onMounted(loadMenuTree);

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入菜单名称' },
      fieldName: 'menuName',
      label: '菜单名称',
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

function buildMenuTree(list: SysMenu[]): SysMenu[] {
  const nodes = new Map<number, SysMenu>();
  list.forEach((item) => nodes.set(item.menuId, { ...item, children: [] }));
  const roots: SysMenu[] = [];
  nodes.forEach((item) => {
    const parent = item.parentId ? nodes.get(item.parentId) : undefined;
    if (parent) {
      (parent.children ??= []).push(item);
    } else {
      roots.push(item);
    }
  });
  const sortTree = (items: SysMenu[]) => {
    items.sort(
      (a, b) => (a.orderNum ?? 0) - (b.orderNum ?? 0) || a.menuId - b.menuId,
    );
    items.forEach((item) => {
      if (item.children?.length) {
        sortTree(item.children);
      } else {
        delete item.children;
      }
    });
  };
  sortTree(roots);
  return roots;
}

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { field: 'menuName', minWidth: 200, title: '菜单名称', treeNode: true },
    { field: 'icon', title: '图标', width: 110 },
    { field: 'orderNum', title: '排序', width: 70 },
    { field: 'perms', minWidth: 170, title: '权限标识' },
    { field: 'component', minWidth: 190, title: '组件路径' },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 90 },
    {
      field: 'visible',
      slots: { default: 'visible' },
      title: '显示',
      width: 90,
    },
    { field: 'createTime', title: '创建时间', width: 185 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 340 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: { enabled: false },
  proxyConfig: {
    ajax: {
      query: async (_params, formValues) => {
        const items = await getMenuListApi({
          menuName: formValues?.menuName || undefined,
          status: formValues?.status || undefined,
        });
        const tree = buildMenuTree(items);
        return { items: tree, total: tree.length };
      },
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
  treeConfig: { childrenField: 'children', rowField: 'menuId' },
};

const editOpen = ref(false);
const editingId = ref<null | number>(null);

function blankForm() {
  return {
    parentId: 0 as number,
    menuType: 'C',
    menuName: '',
    orderNum: 0,
    path: '',
    component: '',
    perms: '',
    icon: '',
    isFrame: '1',
    isCache: '0',
    visible: '0',
    status: '0',
    query: '',
  };
}

const menuForm = reactive(blankForm());

function collectIds(nodes: MenuTreeNode[], id: number): Set<number> {
  const ids = new Set<number>();
  function collectAll(node: MenuTreeNode, set: Set<number>) {
    set.add(node.id);
    node.children?.forEach((child) => collectAll(child, set));
  }
  function walk(list: MenuTreeNode[]): boolean {
    for (const node of list) {
      if (node.id === id) {
        collectAll(node, ids);
        return true;
      }
      if (node.children && walk(node.children)) {
        return true;
      }
    }
    return false;
  }
  walk(nodes);
  return ids;
}

function toTreeOptions(
  nodes: MenuTreeNode[],
  disabledIds: Set<number>,
): TreeOption[] {
  return nodes.map((node) => ({
    id: node.id,
    label: node.label,
    disabled: disabledIds.has(node.id),
    children: node.children?.length
      ? toTreeOptions(node.children, disabledIds)
      : undefined,
  }));
}

function parentTreeOptions() {
  const disabled = editingId.value
    ? collectIds(menuTree.value, editingId.value)
    : new Set<number>();
  return [
    {
      id: 0,
      label: '主目录',
      children: toTreeOptions(menuTree.value, disabled),
    },
  ];
}

function openCreate(parentId = 0) {
  editingId.value = null;
  Object.assign(menuForm, blankForm(), { parentId });
  loadMenuTree();
  editOpen.value = true;
}

function openEdit(row: SysMenu) {
  editingId.value = row.menuId;
  Object.assign(menuForm, {
    parentId: row.parentId ?? 0,
    menuType: row.menuType || 'C',
    menuName: row.menuName,
    orderNum: row.orderNum ?? 0,
    path: row.path ?? '',
    component: row.component ?? '',
    perms: row.perms ?? '',
    icon: row.icon ?? '',
    isFrame: row.isFrame || '1',
    isCache: row.isCache || '0',
    visible: row.visible || '0',
    status: row.status || '0',
    query: row.query ?? '',
  });
  loadMenuTree();
  editOpen.value = true;
}

async function saveMenu() {
  if (!menuForm.menuName.trim()) {
    message.warning('请填写菜单名称');
    return;
  }
  if (
    (menuForm.menuType === 'M' || menuForm.menuType === 'C') &&
    !menuForm.path.trim()
  ) {
    message.warning('目录和菜单必须填写路由地址');
    return;
  }
  if (menuForm.menuType === 'C' && !menuForm.component.trim()) {
    message.warning('菜单必须填写组件路径');
    return;
  }
  if (menuForm.menuType === 'F' && !menuForm.perms.trim()) {
    message.warning('按钮必须填写权限标识');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      parentId: menuForm.parentId ?? 0,
      menuType: menuForm.menuType,
      menuName: menuForm.menuName.trim(),
      orderNum: menuForm.orderNum ?? 0,
      path: menuForm.path.trim(),
      component: menuForm.component.trim(),
      perms: menuForm.perms.trim(),
      icon: menuForm.icon.trim(),
      isFrame: menuForm.isFrame,
      isCache: menuForm.isCache,
      visible: menuForm.visible,
      status: menuForm.status,
      query: menuForm.query.trim(),
      ...(editingId.value ? { menuId: editingId.value } : {}),
    };
    await (editingId.value ? updateMenuApi(payload) : addMenuApi(payload));
    message.success('保存成功');
    editOpen.value = false;
    await loadMenuTree();
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function removeMenu(row: SysMenu) {
  Modal.confirm({
    content: `确认删除菜单「${row.menuName}」?存在子菜单或已分配角色时不可删除`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deleteMenuApi(row.menuId);
      message.success('已删除');
      await loadMenuTree();
      refreshKey.value++;
    },
    title: '删除菜单',
  });
}

// ==================== 分配角色 ====================
const authRoleOpen = ref(false);
const authRoleLoading = ref(false);
const authRoleSaving = ref(false);
const authRoleMenu = ref<Record<string, any>>({});
const authRoleRoles = ref<Record<string, any>[]>([]);
const authRoleSelected = ref<number[]>([]);

const authRoleColumns = [
  { dataIndex: 'roleName', title: '角色名称' },
  { dataIndex: 'roleKey', title: '权限字符' },
  { dataIndex: 'createTime', title: '创建时间', width: 180 },
];

async function openAuthRole(row: SysMenu) {
  authRoleMenu.value = row;
  authRoleOpen.value = true;
  authRoleLoading.value = true;
  authRoleRoles.value = [];
  authRoleSelected.value = [];
  try {
    const data = await getMenuAuthRoleApi(row.menuId);
    authRoleRoles.value = data.roles;
    authRoleSelected.value = [...new Set([...data.checkedRoleIds, 1])];
  } finally {
    authRoleLoading.value = false;
  }
}

async function submitAuthRole() {
  const menuId = authRoleMenu.value.menuId;
  if (!menuId) return;
  authRoleSaving.value = true;
  try {
    await updateMenuAuthRoleApi(
      menuId,
      authRoleSelected.value.filter((id) => id !== 1),
    );
    message.success('菜单角色授权已更新');
    authRoleOpen.value = false;
  } finally {
    authRoleSaving.value = false;
  }
}

// ==================== 授权用户(只读) ====================
const authUserOpen = ref(false);
const authUserLoading = ref(false);
const authUserMenu = ref<Record<string, any>>({});
const authUserAll = ref<MenuAuthUser[]>([]);
const authUserKeyword = ref('');

const authUserColumns = [
  { dataIndex: 'userName', title: '用户账号', width: 140 },
  { dataIndex: 'nickName', title: '用户名称', width: 140 },
  { dataIndex: 'deptName', title: '归属部门', minWidth: 160 },
  { dataIndex: 'roleNames', title: '拥有权限的角色', minWidth: 240 },
];

const filteredAuthUsers = computed(() => {
  const kw = authUserKeyword.value.trim().toLowerCase();
  if (!kw) return authUserAll.value;
  return authUserAll.value.filter((u) =>
    [u.userName, u.nickName, u.deptName].some((v) =>
      String(v ?? '')
        .toLowerCase()
        .includes(kw),
    ),
  );
});

async function openAuthUsers(row: SysMenu) {
  authUserMenu.value = row;
  authUserOpen.value = true;
  authUserLoading.value = true;
  authUserKeyword.value = '';
  authUserAll.value = [];
  try {
    authUserAll.value = await getMenuAuthUsersApi(row.menuId);
  } finally {
    authUserLoading.value = false;
  }
}

function menuTypeLabel(type?: string) {
  if (type === 'M') return '目录';
  if (type === 'C') return '菜单';
  return '按钮';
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
      <Button type="primary" @click="openCreate(0)">新增菜单</Button>
      <Button danger @click="confirmBatchDeleteMenu">批量删除</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="row.status === '0' ? '正常' : '停用'"
        :tone="row.status === '0' ? 'green' : undefined"
      />
    </template>
    <template #visible="{ row }">
      <BaseStatusTag
        :text="row.visible === '0' ? '显示' : '隐藏'"
        :tone="row.visible === '0' ? 'blue' : undefined"
      />
    </template>
    <template #action="{ row }">
      <Button
        v-if="row.menuType !== 'F'"
        size="small"
        type="link"
        @click="openCreate(row.menuId)"
      >
        新增
      </Button>
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="openAuthRole(row)">
        分配角色
      </Button>
      <Button size="small" type="link" @click="openAuthUsers(row)">
        授权用户
      </Button>
      <Button danger size="small" type="link" @click="removeMenu(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? `编辑菜单 · ${menuForm.menuName}` : '新增菜单'"
    wrap-class-name="base-modal-md"
    @ok="saveMenu"
  >
    <Form layout="vertical">
      <div class="base-form-grid-2">
        <FormItem label="上级菜单">
          <TreeSelect
            v-model:value="menuForm.parentId"
            :tree-data="parentTreeOptions()"
            :field-names="{ label: 'label', value: 'id', children: 'children' }"
            placeholder="请选择上级菜单"
            tree-default-expand-all
          />
        </FormItem>
        <FormItem label="菜单类型">
          <Radio.Group v-model:value="menuForm.menuType">
            <Radio value="M">目录</Radio>
            <Radio value="C">菜单</Radio>
            <Radio value="F">按钮</Radio>
          </Radio.Group>
        </FormItem>
        <FormItem label="菜单名称" required>
          <Input
            v-model:value="menuForm.menuName"
            placeholder="请输入菜单名称"
          />
        </FormItem>
        <FormItem label="显示排序">
          <InputNumber
            v-model:value="menuForm.orderNum"
            :min="0"
            :precision="0"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType !== 'F'" label="路由地址">
          <Input
            v-model:value="menuForm.path"
            placeholder="如:system 或 user"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType === 'C'" label="组件路径">
          <Input
            v-model:value="menuForm.component"
            placeholder="如:system/user/index"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType !== 'M'" label="权限标识">
          <Input
            v-model:value="menuForm.perms"
            placeholder="如:system:user:list"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType !== 'F'" label="菜单图标">
          <Input v-model:value="menuForm.icon" placeholder="如:system" />
        </FormItem>
        <FormItem v-if="menuForm.menuType !== 'F'" label="是否外链">
          <Select
            v-model:value="menuForm.isFrame"
            :options="[
              { label: '是', value: '0' },
              { label: '否', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType === 'C'" label="是否缓存">
          <Select
            v-model:value="menuForm.isCache"
            :options="[
              { label: '缓存', value: '0' },
              { label: '不缓存', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem v-if="menuForm.menuType !== 'F'" label="显示状态">
          <Select
            v-model:value="menuForm.visible"
            :options="[
              { label: '显示', value: '0' },
              { label: '隐藏', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem label="菜单状态">
          <Select
            v-model:value="menuForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem
          v-if="menuForm.menuType !== 'F'"
          class="base-col-span-full"
          label="路由参数"
        >
          <!-- eslint-disable vue/html-quotes -- JSON 示例内含双引号,oxfmt 与 html-quotes 规则冲突 -->
          <Input
            v-model:value="menuForm.query"
            placeholder='如:{"id": 1, "name": "ry"}'
          />
          <!-- eslint-enable vue/html-quotes -->
        </FormItem>
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="authRoleOpen"
    :confirm-loading="authRoleSaving"
    ok-text="保存"
    :title="`分配角色 · ${authRoleMenu.menuName || ''}`"
    wrap-class-name="base-modal-lg"
    @ok="submitAuthRole"
  >
    <Spin :spinning="authRoleLoading">
      <Descriptions bordered :column="3" size="small">
        <DescriptionsItem label="菜单名称">
          {{ authRoleMenu.menuName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="菜单类型">
          {{ menuTypeLabel(authRoleMenu.menuType) }}
        </DescriptionsItem>
        <DescriptionsItem label="权限标识">
          {{ authRoleMenu.perms || '—' }}
        </DescriptionsItem>
      </Descriptions>
      <p class="menu-auth-tip">
        勾选即代表该角色拥有此菜单；超级管理员天然拥有全部权限，无需勾选。
      </p>
      <Table
        :columns="authRoleColumns"
        :data-source="authRoleRoles"
        :pagination="false"
        :row-selection="{
          selectedRowKeys: authRoleSelected,
          onChange: (keys: any[]) => (authRoleSelected = keys.map(Number)),
          getCheckboxProps: (record: any) => ({
            disabled: record.roleId === 1,
          }),
        }"
        row-key="roleId"
        size="middle"
      />
    </Spin>
  </Modal>

  <Modal
    v-model:open="authUserOpen"
    :footer="null"
    :title="`授权用户 · ${authUserMenu.menuName || ''}（${authUserAll.length} 人）`"
    wrap-class-name="base-modal-lg"
  >
    <Spin :spinning="authUserLoading">
      <Descriptions bordered :column="3" size="small">
        <DescriptionsItem label="菜单名称">
          {{ authUserMenu.menuName || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="菜单类型">
          {{ menuTypeLabel(authUserMenu.menuType) }}
        </DescriptionsItem>
        <DescriptionsItem label="权限标识">
          {{ authUserMenu.perms || '—' }}
        </DescriptionsItem>
      </Descriptions>
      <div class="menu-auth-toolbar">
        <Input
          v-model:value="authUserKeyword"
          allow-clear
          class="menu-auth-search"
          placeholder="搜索用户账号 / 名称 / 部门"
        />
        <span class="menu-auth-hint">
          超级管理员天然拥有全部菜单权限，其余用户经角色授权后可见
        </span>
      </div>
      <Table
        :columns="authUserColumns"
        :data-source="filteredAuthUsers"
        :pagination="{ pageSize: 8, size: 'small', showSizeChanger: false }"
        :scroll="{ y: 320 }"
        row-key="userId"
        size="middle"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'roleNames'">
            <span v-if="record.userId === 1">超级管理员</span>
            <span v-else>{{ record.roleNames || '—' }}</span>
          </template>
        </template>
      </Table>
    </Spin>
  </Modal>
</template>

<style scoped>
.base-form-grid-2 :deep(.ant-form-item) {
  margin-bottom: 14px;
}

.menu-auth-tip {
  margin: 12px 0;
  color: var(--base-muted);
}

.menu-auth-toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin: 14px 0 10px;
}

.menu-auth-search {
  width: 280px;
}

.menu-auth-hint {
  font-size: 12px;
  color: var(--base-muted);
}
</style>
