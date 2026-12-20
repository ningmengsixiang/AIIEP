<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type { PurchaseRequest } from '#/api/purchase';

import { computed, onMounted, ref } from 'vue';

import { BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  Empty,
  Form,
  FormItem,
  message,
  Spin,
  Textarea,
} from 'ant-design-vue';

import { getPurchaseByNoApi, saveBudgetApi } from '#/api/purchase';

import { formatMoney } from './options';

/**
 * 流程任务详情「预算校验」页签:财务节点专属,按金额给出预算处理建议
 * - 节点配置该页签 editable=true 时为可写:填写核减意见并保存(写入审批记录)
 * - 否则只读:展示已留存的核对记录
 */
const props = defineProps<{
  businessKey?: string;
  editable?: boolean;
  /** 当前页签是否激活:页签级操作按钮经 Teleport 渲染到页面操作条 */
  isActive?: boolean;
}>();
const emit = defineEmits<{ changed: [] }>();

const budgetSubjectMap: Record<string, string> = {
  office: '办公费',
  it: '设备采购费',
  software: '软件与服务费',
  marketing: '市场推广费',
  other: '其他支出',
};

const loading = ref(false);
const saving = ref(false);
const purchase = ref<null | PurchaseRequest>(null);
const budgetOpinion = ref('');

const conclusion = computed<{
  detail: string;
  semantic: BaseSemantic;
  text: string;
}>(() => {
  const amount = Number(purchase.value?.amount ?? 0);
  if (amount > 100_000) {
    return {
      detail: '金额超过 10 万元,需占用专项预算,建议核对年度预算余额后再同意。',
      semantic: 'risk',
      text: '需专项预算审批',
    };
  }
  if (amount > 20_000) {
    return {
      detail: '金额超过 2 万元,需占用部门季度预算,建议确认本季度剩余额度。',
      semantic: 'attention',
      text: '占用部门季度预算',
    };
  }
  return {
    detail: '金额在部门日常预算范围内,无需额外预算调剂。',
    semantic: 'positive',
    text: '部门预算内',
  };
});

async function load() {
  if (!props.businessKey) return;
  loading.value = true;
  try {
    purchase.value = await getPurchaseByNoApi(props.businessKey);
    budgetOpinion.value = purchase.value?.budgetOpinion ?? '';
  } catch {
    purchase.value = null;
  } finally {
    loading.value = false;
  }
}

async function submitBudget() {
  const opinion = budgetOpinion.value.trim();
  if (!opinion) {
    message.warning('请填写预算核减意见');
    return;
  }
  if (!purchase.value?.id) return;
  saving.value = true;
  try {
    await saveBudgetApi(purchase.value.id, { budgetOpinion: opinion });
    message.success('预算核减意见已保存');
    await load();
    emit('changed');
  } finally {
    saving.value = false;
  }
}

onMounted(load);
</script>

<template>
  <Spin :spinning="loading">
    <template v-if="purchase">
      <Descriptions bordered :column="3" size="small">
        <DescriptionsItem label="预算科目">
          {{ budgetSubjectMap[purchase.category ?? ''] ?? '其他支出' }}
        </DescriptionsItem>
        <DescriptionsItem label="采购金额">
          {{ formatMoney(purchase.amount) }}
        </DescriptionsItem>
        <DescriptionsItem label="预算结论">
          <BaseStatusTag
            :semantic="conclusion.semantic"
            :text="conclusion.text"
          />
        </DescriptionsItem>
        <DescriptionsItem label="核对说明" :span="3">
          {{ conclusion.detail }}
        </DescriptionsItem>
      </Descriptions>

      <template v-if="editable">
        <Form class="budget-opinion-form" layout="vertical">
          <FormItem label="预算核减意见" required>
            <Textarea
              v-model:value="budgetOpinion"
              :rows="3"
              placeholder="填写预算核对结论或核减意见,保存后写入审批记录"
            />
          </FormItem>
          <Teleport v-if="isActive" to=".flow-task-detail__action-bar">
            <Button :loading="saving" type="primary" @click="submitBudget">
              保存意见
            </Button>
          </Teleport>
        </Form>
      </template>
      <Descriptions
        v-else-if="purchase.budgetOpinion"
        bordered
        class="budget-opinion-summary"
        :column="3"
        size="small"
      >
        <DescriptionsItem label="预算核减意见" :span="3">
          {{ purchase.budgetOpinion }}
        </DescriptionsItem>
        <DescriptionsItem label="校对人">
          {{ purchase.budgetCheckName || purchase.budgetCheckBy || '—' }}
        </DescriptionsItem>
        <DescriptionsItem label="校对时间" :span="2">
          {{ purchase.budgetCheckTime || '—' }}
        </DescriptionsItem>
      </Descriptions>

      <p class="mt-3 text-[var(--base-neutral-500)]">
        {{
          editable
            ? '当前节点已开放本页签编辑:填写预算核减意见保存后,内容将同步写入审批记录。'
            : '本页签为财务节点专属:由流程节点配置控制可见角色,供财务办理人核对预算后提交审批意见。'
        }}
      </p>
    </template>
    <Empty v-else description="未查询到关联采购单据" />
  </Spin>
</template>

<style scoped>
/* antd Form/Descriptions 自带 margin:0 重置,会压过 Tailwind 层的 mt-*,
   与上方信息表格的间距用 scoped 样式兜底 */
.budget-opinion-form,
.budget-opinion-summary {
  margin-top: var(--base-space-6);
}
</style>
