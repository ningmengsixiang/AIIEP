<script lang="ts" setup>
import { reactive, ref } from 'vue';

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

import { addPurchaseApi, submitPurchaseApi } from '#/api/purchase';

import { purchaseCategoryOptions } from './options';

/** 新建采购申请:只创建草稿,编辑/提交统一在流程任务详情页完成 */
const emit = defineEmits<{ saved: [] }>();

const open = ref(false);
const saving = ref(false);
const submitting = ref(false);

const emptyForm = () => ({
  amount: undefined as number | undefined,
  category: undefined as string | undefined,
  reason: '',
  remark: '',
  supplier: '',
  title: '',
});

const form = reactive(emptyForm());

function show() {
  Object.assign(form, emptyForm());
  open.value = true;
}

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

/** 保存:新建存为草稿 */
async function save() {
  if (!validate()) return;
  saving.value = true;
  try {
    await addPurchaseApi(buildPayload());
    message.success('采购申请已创建(草稿)');
    open.value = false;
    emit('saved');
  } finally {
    saving.value = false;
  }
}

/** 提交:先创建草稿再发起审批流程 */
async function saveAndSubmit() {
  if (!validate()) return;
  submitting.value = true;
  try {
    const res = await addPurchaseApi(buildPayload());
    await submitPurchaseApi(res.data.id);
    message.success('已提交,进入审批流程');
    open.value = false;
    emit('saved');
  } finally {
    submitting.value = false;
  }
}

defineExpose({ show });
</script>

<template>
  <Modal
    v-model:open="open"
    title="新建采购申请"
    wrap-class-name="base-modal-sm"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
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
        <FormItem label="申请事由">
          <Textarea
            v-model:value="form.reason"
            :maxlength="500"
            :rows="3"
            placeholder="选填,说明采购用途与必要性"
          />
        </FormItem>
        <FormItem label="备注">
          <Textarea
            v-model:value="form.remark"
            :maxlength="500"
            :rows="2"
            placeholder="选填"
          />
        </FormItem>
      </div>
    </Form>

    <template #footer>
      <Button @click="open = false">取消</Button>
      <Button :disabled="submitting" :loading="saving" @click="save">
        保存
      </Button>
      <Button
        :disabled="saving"
        :loading="submitting"
        type="primary"
        @click="saveAndSubmit"
      >
        提交
      </Button>
    </template>
  </Modal>
</template>
