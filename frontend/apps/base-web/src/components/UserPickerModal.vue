<script lang="ts" setup>
import type { SysDept, SysPost, SysRole, UserPickerUser } from '#/api/system';

import { computed, ref } from 'vue';

import { Empty, Input, Modal, Select, Spin, Tree } from 'ant-design-vue';

import { getUserPickerApi } from '#/api/system';

/** 通用选人弹窗:左侧机构树,右侧人员列表;支持按部门/角色/岗位过滤与姓名、账号搜索 */

const props = defineProps<{ multiple?: boolean; title?: string }>();
const emit = defineEmits<{ confirm: [users: UserPickerUser[]] }>();

/** 「全公司」虚拟根节点 key,选中即不过滤部门 */
const ALL_DEPT = 'all';
interface DeptTreeNode {
  children?: DeptTreeNode[];
  key: number | string;
  title: string;
}

const open = ref(false);
const loading = ref(false);

const depts = ref<SysDept[]>([]);
const roles = ref<SysRole[]>([]);
const posts = ref<SysPost[]>([]);
const users = ref<UserPickerUser[]>([]);

const deptKey = ref<number | string>(ALL_DEPT);
const keyword = ref('');
const roleId = ref<number | undefined>();
const postId = ref<number | undefined>();
const selectedIds = ref<number[]>([]);

const roleOptions = computed(() =>
  roles.value.map((role) => ({ label: role.roleName, value: role.roleId })),
);
const postOptions = computed(() =>
  posts.value.map((post) => ({ label: post.postName, value: post.postId })),
);

/** 部门父子关系(parentId → 直属子部门) */
const deptChildren = computed(() => {
  const map = new Map<number, SysDept[]>();
  for (const dept of depts.value) {
    const pid = dept.parentId ?? 0;
    const list = map.get(pid) ?? [];
    list.push(dept);
    map.set(pid, list);
  }
  return map;
});

/** 机构树:全公司虚拟根 + 平铺部门组装的树 */
const deptTreeData = computed<DeptTreeNode[]>(() => {
  const ids = new Set(depts.value.map((dept) => dept.deptId));
  const build = (dept: SysDept): DeptTreeNode => ({
    children: (deptChildren.value.get(dept.deptId) ?? []).map((child) =>
      build(child),
    ),
    key: dept.deptId,
    title: dept.deptName ?? '',
  });
  return [
    {
      children: depts.value
        .filter((dept) => !ids.has(dept.parentId ?? -1))
        .map((dept) => build(dept)),
      key: ALL_DEPT,
      title: '全公司',
    },
  ];
});

/** 选中部门的部门范围(含全部下级),null 表示不限制 */
const deptScope = computed<null | Set<number>>(() => {
  if (deptKey.value === ALL_DEPT) return null;
  const scope = new Set<number>();
  const walk = (id: number) => {
    scope.add(id);
    for (const child of deptChildren.value.get(id) ?? []) {
      walk(child.deptId);
    }
  };
  walk(Number(deptKey.value));
  return scope;
});

const deptNameMap = computed(
  () => new Map(depts.value.map((dept) => [dept.deptId, dept.deptName])),
);

function deptNameOf(id?: number) {
  return id === undefined ? '' : (deptNameMap.value.get(id) ?? '');
}

/** 逗号分隔 id 串 → number[] */
function parseIds(value?: string) {
  return (value ?? '').split(',').filter(Boolean).map(Number);
}

const filteredUsers = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  const scope = deptScope.value;
  return users.value.filter((user) => {
    if (scope && !scope.has(user.deptId ?? -1)) return false;
    if (
      kw &&
      !(
        (user.nickName ?? '').toLowerCase().includes(kw) ||
        (user.userName ?? '').toLowerCase().includes(kw)
      )
    ) {
      return false;
    }
    if (
      roleId.value !== undefined &&
      !parseIds(user.roleIds).includes(roleId.value)
    ) {
      return false;
    }
    if (
      postId.value !== undefined &&
      !parseIds(user.postIds).includes(postId.value)
    ) {
      return false;
    }
    return true;
  });
});

function onDeptSelect(keys: (number | string)[]) {
  deptKey.value = keys[0] ?? ALL_DEPT;
}

function toggleUser(id: number) {
  if (props.multiple) {
    selectedIds.value = selectedIds.value.includes(id)
      ? selectedIds.value.filter((value) => value !== id)
      : [...selectedIds.value, id];
  } else {
    selectedIds.value = [id];
  }
}

function handleOk() {
  const picked = users.value.filter((user) =>
    selectedIds.value.includes(user.userId),
  );
  if (picked.length === 0) return;
  emit('confirm', picked);
  open.value = false;
}

/** 打开弹窗并加载数据(每次打开重置条件与已选) */
async function show() {
  deptKey.value = ALL_DEPT;
  keyword.value = '';
  roleId.value = undefined;
  postId.value = undefined;
  selectedIds.value = [];
  open.value = true;
  loading.value = true;
  try {
    const data = await getUserPickerApi();
    depts.value = data.depts;
    roles.value = data.roles;
    posts.value = data.posts;
    users.value = data.users;
  } finally {
    loading.value = false;
  }
}

defineExpose({ show });
</script>

<template>
  <Modal
    v-model:open="open"
    :ok-button-props="{ disabled: selectedIds.length === 0 }"
    ok-text="确定"
    :title="title ?? '选择人员'"
    wrap-class-name="base-modal-md"
    @ok="handleOk"
  >
    <!-- 左侧机构树 + 右侧人员列表,属规范豁免的复杂双栏布局,不走表单网格 -->
    <Spin :spinning="loading">
      <div class="user-picker-body">
        <div class="user-picker-depts">
          <Tree
            block-node
            default-expand-all
            :selected-keys="[deptKey]"
            :tree-data="deptTreeData"
            @select="onDeptSelect"
          />
        </div>
        <div class="user-picker-main">
          <div class="user-picker-filters">
            <Input
              v-model:value="keyword"
              allow-clear
              placeholder="姓名 / 账号"
            />
            <Select
              v-model:value="roleId"
              allow-clear
              class="user-picker-filter"
              :options="roleOptions"
              placeholder="按角色过滤"
              show-search
            />
            <Select
              v-model:value="postId"
              allow-clear
              class="user-picker-filter"
              :options="postOptions"
              placeholder="按岗位过滤"
              show-search
            />
          </div>
          <div class="user-picker-list">
            <template v-if="filteredUsers.length > 0">
              <div
                v-for="user in filteredUsers"
                :key="user.userId"
                class="user-picker-row"
                :class="{ 'is-active': selectedIds.includes(user.userId) }"
                @click="toggleUser(user.userId)"
              >
                <span class="user-picker-name">
                  {{ user.nickName || user.userName }}
                  <span class="user-picker-account">
                    ({{ user.userName }})
                  </span>
                </span>
                <span class="user-picker-dept">{{
                  deptNameOf(user.deptId)
                }}</span>
              </div>
            </template>
            <Empty
              v-else
              description="无符合条件的人员"
              :image="Empty.PRESENTED_IMAGE_SIMPLE"
            />
          </div>
        </div>
      </div>
    </Spin>
  </Modal>
</template>

<style scoped>
.user-picker-body {
  display: flex;
  gap: 12px;
  height: 56vh;
  min-height: 360px;
}

.user-picker-depts {
  flex-shrink: 0;
  width: 200px;
  padding-right: 8px;
  overflow: auto;
  border-right: 1px solid var(--base-neutral-100);
}

.user-picker-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.user-picker-filters {
  display: flex;
  gap: 8px;
}

.user-picker-filter {
  flex-shrink: 0;
  width: 140px;
}

.user-picker-list {
  flex: 1;
  overflow: auto;
}

.user-picker-row {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  padding: 6px 8px;
  cursor: pointer;
  border-radius: 6px;
}

.user-picker-row:hover {
  background: var(--base-neutral-100);
}

.user-picker-row.is-active {
  color: var(--base-primary-700);
  background: var(--base-primary-50);
}

.user-picker-account {
  margin-left: 4px;
  font-size: 12px;
  color: var(--base-neutral-400);
}

.user-picker-dept {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--base-neutral-400);
}
</style>
