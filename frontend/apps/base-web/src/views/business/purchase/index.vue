<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { PurchaseRequest } from '#/api/purchase';

import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useUserStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import { Button, message, Modal } from 'ant-design-vue';

import { deletePurchaseApi, getPurchaseListApi } from '#/api/purchase';

import {
  formatMoney,
  optionLabel,
  purchaseCategoryOptions,
  purchaseStatusOptions,
  purchaseStatusSemantic,
} from './options';
import PurchaseFormModal from './PurchaseFormModal.vue';

defineOptions({ name: 'BusinessPurchase' });

const router = useRouter();
const userStore = useUserStore();
const refreshKey = ref(0);
const formModalRef = ref<InstanceType<typeof PurchaseFormModal>>();

const isAdmin = computed(
  () =>
    userStore.userInfo?.roles?.some(
      (role) => role === 'admin' || role === 'superadmin',
    ) ?? false,
);

// 删除仅申请人本人或管理员可操作(与后端 requireCreator 对齐)
function canOperate(row: PurchaseRequest) {
  return (
    isAdmin.value || row.createBy === String(userStore.userInfo?.userId ?? '')
  );
}

function openCreate() {
  formModalRef.value?.show();
}

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入采购单号' },
      fieldName: 'requestNo',
      label: '采购单号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入标题' },
      fieldName: 'title',
      label: '标题',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: purchaseCategoryOptions,
        placeholder: '请选择采购类别',
      },
      fieldName: 'category',
      label: '采购类别',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: purchaseStatusOptions,
        placeholder: '请选择状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'title',
      minWidth: 220,
      slots: { default: 'title' },
      title: '标题',
    },
    { field: 'requestNo', title: '采购单号', width: 150 },
    {
      field: 'category',
      slots: { default: 'category' },
      title: '类别',
      width: 110,
    },
    {
      align: 'right',
      field: 'amount',
      slots: { default: 'amount' },
      title: '金额',
      width: 140,
    },
    { field: 'applicantName', title: '申请人', width: 100 },
    { field: 'deptName', minWidth: 140, title: '申请部门' },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 140,
    },
    { field: 'createTime', title: '创建时间', width: 170 },
    { fixed: 'right', slots: { default: 'action' }, title: '操作', width: 120 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getPurchaseListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function goOpen(row: PurchaseRequest) {
  if (row.status === '0' || !row.processInstanceId) {
    router.push({
      path: '/myflow/task-detail',
      query: { businessKey: row.requestNo, process: 'purchase_approval' },
    });
    return;
  }
  router.push({
    path: '/myflow/task-detail',
    query: { instanceId: row.processInstanceId },
  });
}

/** 处理:当前登录人是审批节点办理人,进入统一的流程任务详情页 */
function goHandle(taskId: string) {
  router.push({ path: '/myflow/task-detail', query: { taskId } });
}

function requireId(row: PurchaseRequest) {
  if (!row.id) throw new Error('单据 ID 缺失');
  return row.id;
}

function confirmDelete(row: PurchaseRequest) {
  Modal.confirm({
    content: `确认删除采购申请 ${row.requestNo}?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await deletePurchaseApi([requireId(row)]);
      message.success('已删除');
      refreshKey.value++;
    },
    title: '删除采购申请',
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
      <Button type="primary" @click="openCreate">新建采购申请</Button>
    </template>

    <template #title="{ row }">
      <Button size="small" type="link" @click="goOpen(row)">
        {{ row.title }}
      </Button>
    </template>
    <template #category="{ row }">
      {{ optionLabel(purchaseCategoryOptions, row.category) }}
    </template>
    <template #amount="{ row }">{{ formatMoney(row.amount) }}</template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="purchaseStatusSemantic[row.status] ?? 'neutral'"
        :text="
          row.status === '1' && row.currentNodeName
            ? row.currentNodeName
            : optionLabel(purchaseStatusOptions, row.status)
        "
      />
    </template>

    <template #action="{ row }">
      <Button
        v-if="row.handleTaskId"
        class="purchase-action-btn--handle"
        size="small"
        type="link"
        @click="goHandle(row.handleTaskId)"
      >
        处理
      </Button>
      <Button
        v-else-if="row.status === '0' && canOperate(row)"
        danger
        size="small"
        type="link"
        @click="confirmDelete(row)"
      >
        删除
      </Button>
      <Button
        v-else
        class="purchase-action-btn--view"
        size="small"
        type="link"
        @click="goOpen(row)"
      >
        查看
      </Button>
    </template>
  </BaseSearchTablePage>

  <PurchaseFormModal ref="formModalRef" @saved="refreshKey++" />
</template>

<style scoped>
/* 操作列导航按钮:亮色给处理,深色给查看(删除保持 danger 红) */
.purchase-action-btn--handle,
.purchase-action-btn--handle:hover {
  color: var(--base-tone-magenta);
}

.purchase-action-btn--view,
.purchase-action-btn--view:hover {
  color: var(--base-tone-blue);
}
</style>
