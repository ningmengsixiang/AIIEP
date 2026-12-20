<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysPost, UserPickerUser } from '#/api/system';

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
  Textarea,
} from 'ant-design-vue';

import {
  addPostApi,
  assignUserPostApi,
  deletePostApi,
  getPostListApi,
  updatePostApi,
} from '#/api/system';
import UserPickerModal from '#/components/UserPickerModal.vue';

defineOptions({ name: 'SystemPost' });

const tablePageRef = ref();
const refreshKey = ref(0);

function getSelectedPosts(): SysPost[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as SysPost[];
}

function confirmBatchDeletePost() {
  const rows = getSelectedPosts();
  if (rows.length === 0) {
    message.warning('请先勾选要删除的岗位');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 个岗位?已分配用户的岗位会导致删除失败`,
    okType: 'danger',
    title: '批量删除岗位',
    onOk: async () => {
      await deletePostApi(rows.map((r) => r.postId).join(','));
      message.success('选中的岗位已删除');
      refreshKey.value++;
    },
  });
}

const userPickerRef = ref<InstanceType<typeof UserPickerModal>>();
const pickerPost = ref<null | SysPost>(null);

function openAssignUser(row: SysPost) {
  pickerPost.value = row;
  userPickerRef.value?.show();
}

async function onPickPostUsers(users: UserPickerUser[]) {
  const post = pickerPost.value;
  if (!post) return;
  const picked = users.filter((u) => u.userId !== 1);
  if (picked.length < users.length) {
    message.info('已忽略超级管理员账号');
  }
  if (picked.length === 0) return;
  await assignUserPostApi(
    post.postId,
    picked.map((u) => u.userId),
  );
  message.success(
    `已将 ${picked.length} 个用户追加到「${post.postName ?? ''}」`,
  );
  refreshKey.value++;
}

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入岗位编码' },
      fieldName: 'postCode',
      label: '岗位编码',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入岗位名称' },
      fieldName: 'postName',
      label: '岗位名称',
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
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    { field: 'postCode', title: '岗位编码', width: 140 },
    { field: 'postName', title: '岗位名称', minWidth: 180 },
    { field: 'postSort', title: '排序', width: 80 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'remark', title: '备注', minWidth: 180 },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 210,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getPostListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function confirmDeletePost(row: SysPost) {
  Modal.confirm({
    content: `确认删除岗位「${row.postName}»?已分配用户时不可删除`,
    okType: 'danger',
    title: '删除岗位',
    onOk: async () => {
      await deletePostApi(row.postId);
      message.success('岗位已删除');
      refreshKey.value++;
    },
  });
}

const modalOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const postForm = reactive({
  postCode: '',
  postName: '',
  postSort: 0,
  remark: '',
  status: '0',
});

function openCreate() {
  editingId.value = null;
  postForm.postCode = '';
  postForm.postName = '';
  postForm.postSort = 0;
  postForm.remark = '';
  postForm.status = '0';
  modalOpen.value = true;
}

function openEdit(row: SysPost) {
  editingId.value = row.postId;
  postForm.postCode = row.postCode ?? '';
  postForm.postName = row.postName ?? '';
  postForm.postSort = row.postSort ?? 0;
  postForm.remark = row.remark ?? '';
  postForm.status = row.status ?? '0';
  modalOpen.value = true;
}

async function submitPost() {
  if (!postForm.postCode.trim() || !postForm.postName.trim()) {
    message.warning('请填写岗位编码与岗位名称');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      postCode: postForm.postCode.trim(),
      postName: postForm.postName.trim(),
      postSort: postForm.postSort ?? 0,
      remark: postForm.remark.trim(),
      status: postForm.status,
    };
    if (editingId.value) {
      await updatePostApi({ postId: editingId.value, ...payload });
      message.success('岗位已更新');
    } else {
      await addPostApi(payload);
      message.success('岗位已新增');
    }
    modalOpen.value = false;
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
      <Button type="primary" @click="openCreate">新增岗位</Button>
      <Button danger @click="confirmBatchDeletePost">批量删除</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :text="row.status === '0' ? '正常' : '停用'" />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="openAssignUser(row)">
        分配用户
      </Button>
      <Button danger size="small" type="link" @click="confirmDeletePost(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <UserPickerModal
    ref="userPickerRef"
    multiple
    :title="`分配用户 · ${pickerPost?.postName ?? ''}`"
    @confirm="onPickPostUsers"
  />

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? `编辑岗位 · ${postForm.postName}` : '新增岗位'"
    wrap-class-name="base-modal-sm"
    @ok="submitPost"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="岗位编码" required>
          <Input
            v-model:value="postForm.postCode"
            :maxlength="64"
            placeholder="请输入岗位编码"
          />
        </FormItem>
        <FormItem label="岗位名称" required>
          <Input
            v-model:value="postForm.postName"
            :maxlength="50"
            placeholder="请输入岗位名称"
          />
        </FormItem>
        <FormItem label="显示排序">
          <InputNumber
            v-model:value="postForm.postSort"
            :min="0"
            :precision="0"
          />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="postForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="postForm.remark"
            :maxlength="500"
            :rows="3"
            placeholder="请输入备注"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
