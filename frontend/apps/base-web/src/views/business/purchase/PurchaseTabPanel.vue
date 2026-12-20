<script lang="ts" setup>
import type { PurchaseRequest } from '#/api/purchase';

import { computed, reactive, ref, watch } from 'vue';

import { useUserStore } from '@vben/stores';

import {
  Button,
  Empty,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  getPurchaseByNoApi,
  resubmitPurchaseApi,
  submitPurchaseApi,
  updatePurchaseApi,
} from '#/api/purchase';

import { purchaseCategoryOptions } from './options';
import SummaryDescriptions from './SummaryDescriptions.vue';

/**
 * 流程任务详情「采购信息」页签:按业务单号加载单据
 * - 草稿(本人/管理员)或退回至发起人节点且本人可操作:内联编辑,保存/提交
 * - 其余状态:只读摘要
 */
const props = defineProps<{
  businessKey?: string;
  editable?: boolean;
  /** 当前页签是否激活:页签级操作按钮经 Teleport 渲染到页面操作条 */
  isActive?: boolean;
}>();
const emit = defineEmits<{ changed: []; submitted: [instanceId: string] }>();

const userStore = useUserStore();
const loading = ref(false);
const saving = ref(false);
const submitting = ref(false);
const purchase = ref<null | PurchaseRequest>(null);

const form = reactive({
  amount: undefined as number | undefined,
  category: undefined as string | undefined,
  reason: '',
  remark: '',
  supplier: '',
  title: '',
});

const isAdmin = computed(
  () =>
    userStore.userInfo?.roles?.some(
      (role) => role === 'admin' || role === 'superadmin',
    ) ?? false,
);
const canOperate = computed(
  () =>
    isAdmin.value ||
    purchase.value?.createBy === String(userStore.userInfo?.userId ?? ''),
);
/** 可编辑:草稿本人/管理员,或流程停在发起人节点且本人可操作(后端下发 editable) */
const editableMode = computed(() => {
  if (!purchase.value) return false;
  if (purchase.value.status === '0') return canOperate.value;
  return purchase.value.status === '1' && Boolean(purchase.value.editable);
});
const isDraft = computed(() => purchase.value?.status === '0');

async function load() {
  if (!props.businessKey) return;
  loading.value = true;
  try {
    purchase.value = await getPurchaseByNoApi(props.businessKey);
    fillForm();
  } catch {
    purchase.value = null;
  } finally {
    loading.value = false;
  }
}

function fillForm() {
  Object.assign(form, {
    amount: purchase.value?.amount,
    category: purchase.value?.category,
    reason: purchase.value?.reason ?? '',
    remark: purchase.value?.remark ?? '',
    supplier: purchase.value?.supplier ?? '',
    title: purchase.value?.title ?? '',
  });
}

watch(() => props.businessKey, load, { immediate: true });

function validate() {
  if (!form.title.trim()) {
    message.warning('请填写标题');
    return false;
  }
  if (!form.amount || form.amount <= 0) {
    message.warning('请填写大于 0 的采购金额');
    return false;
  }
  return true;
}

function buildPayload() {
  return {
    amount: form.amount,
    category: form.category,
    reason: form.reason.trim(),
    remark: form.remark.trim(),
    supplier: form.supplier.trim(),
    title: form.title.trim(),
  };
}

/** 保存:仅保存修改,不推进流程 */
async function save() {
  const id = purchase.value?.id;
  if (!validate() || !id) return;
  saving.value = true;
  try {
    await updatePurchaseApi({ ...buildPayload(), id });
    message.success('已保存');
    await load();
    emit('changed');
  } finally {
    saving.value = false;
  }
}

/** 提交:草稿先保存再发起流程;退回态保存后重新回到审批链 */
function confirmSubmit() {
  const id = purchase.value?.id;
  if (!validate() || !id) return;
  Modal.confirm({
    content: isDraft.value
      ? '提交后将发起「采购申请审批」流程,确认提交?'
      : '提交后将回到审批流程继续审批,确认提交?',
    okText: '提交',
    title: '提交采购申请',
    onOk: async () => {
      submitting.value = true;
      try {
        const payload = buildPayload();
        if (isDraft.value) {
          await updatePurchaseApi({ ...payload, id });
          const res = await submitPurchaseApi(id);
          // 先刷新为审批中只读态,再交由页面切到实例模式
          await load();
          message.success('已提交,进入审批流程');
          if (res?.data) {
            emit('submitted', String(res.data));
          } else {
            emit('changed');
          }
        } else {
          await resubmitPurchaseApi(id, payload);
          await load();
          message.success('已提交,回到审批流程');
          emit('changed');
        }
      } finally {
        submitting.value = false;
      }
    },
  });
}
</script>

<template>
  <Spin :spinning="loading">
    <template v-if="purchase">
      <Form v-if="editableMode" layout="vertical">
        <div class="base-form-grid-3">
          <FormItem label="标题" required>
            <Input
              v-model:value="form.title"
              :maxlength="100"
              placeholder="如:研发部笔记本电脑采购"
            />
          </FormItem>
          <FormItem label="采购类别">
            <Select
              v-model:value="form.category"
              allow-clear
              :options="purchaseCategoryOptions"
              placeholder="请选择类别"
            />
          </FormItem>
          <FormItem label="采购金额(元)" required>
            <InputNumber
              v-model:value="form.amount"
              :min="0.01"
              :precision="2"
              class="w-full"
              placeholder="请输入金额"
            />
          </FormItem>
          <FormItem label="供应商">
            <Input
              v-model:value="form.supplier"
              :maxlength="100"
              placeholder="选填"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="申请事由">
            <Textarea
              v-model:value="form.reason"
              :maxlength="500"
              :rows="3"
              placeholder="选填,说明采购用途与必要性"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="备注">
            <Textarea
              v-model:value="form.remark"
              :maxlength="500"
              :rows="2"
              placeholder="选填"
            />
          </FormItem>
        </div>
        <Teleport v-if="isActive" to=".flow-task-detail__action-bar">
          <Button :loading="saving" @click="save">保存</Button>
          <Button
            :disabled="saving"
            :loading="submitting"
            type="primary"
            @click="confirmSubmit"
          >
            提交
          </Button>
        </Teleport>
      </Form>

      <template v-else>
        <SummaryDescriptions :purchase="purchase" />
        <p class="mt-3 text-[var(--base-neutral-500)]">
          审批中的单据仅申请人本人在退回至发起人节点后可修改。
        </p>
      </template>
    </template>
    <Empty v-else description="未查询到关联采购单据" />
  </Spin>
</template>
