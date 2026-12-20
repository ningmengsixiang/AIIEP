<script lang="ts" setup>
import type { MenuTreeNode } from '#/api/system';

import { onMounted, ref } from 'vue';

import { Button, Spin, Tree } from 'ant-design-vue';

import { getRoleMenuTreeselectApi } from '#/api/system';
import { getMenuTreeselectApi } from '#/api/system-admin';

const props = defineProps<{ roleId?: number }>();

const loading = ref(false);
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
  // 勾选子项时补齐父级菜单，保证菜单可渲染
  for (const id of next) {
    if (prev.has(id)) continue;
    let parentId = menuParentMap.get(id);
    while (parentId !== undefined) {
      next.add(parentId);
      parentId = menuParentMap.get(parentId);
    }
  }
  // 取消父级时同步取消其下全部子项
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

async function load() {
  loading.value = true;
  try {
    const tree = props.roleId
      ? await getRoleMenuTreeselectApi(props.roleId)
      : { checkedKeys: [] as number[], menus: await getMenuTreeselectApi() };
    menuTree.value = tree.menus;
    menuCheckedKeys.value = (tree.checkedKeys ?? []).map(Number);
    menuParentMap.clear();
    menuChildMap.clear();
    indexMenuTree(tree.menus);
  } finally {
    loading.value = false;
  }
}

function getCheckedKeys(): number[] {
  return [...new Set(menuCheckedKeys.value)];
}

onMounted(load);

defineExpose({ getCheckedKeys });
</script>

<template>
  <Spin :spinning="loading">
    <div class="menu-tree-panel">
      <div class="menu-tree-toolbar">
        <span class="menu-tree-hint">勾选该角色可访问的菜单与操作</span>
        <span>
          <!-- eslint-disable vue/html-closing-bracket-newline -- oxfmt 与该规则冲突,此写法用于消除行内空白 -->
          <Button size="small" type="link" @click="checkAllMenus">全选</Button>
          <Button size="small" type="link" @click="clearMenus">清空</Button>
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
      勾选菜单或按钮时自动补全所属父级；取消父级将同时取消其下子项。保存后该角色重新登录即按新权限访问。
    </div>
  </Spin>
</template>

<style scoped>
.menu-tree-panel {
  overflow: hidden;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
}

.menu-tree-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 12px;
  font-size: 12px;
  background: #fafafa;
  border-bottom: 1px solid #e5e6eb;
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
