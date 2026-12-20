<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type { TestContract } from '#/api/demo';

import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Descriptions,
  DescriptionsItem,
  message,
  Spin,
} from 'ant-design-vue';

import { getTestContractDetailApi } from '#/api/demo';

defineOptions({ name: 'DemoFormDetail' });

const route = useRoute();
const router = useRouter();

const loading = ref(false);
const detail = ref<null | TestContract>(null);

const contractTypeOptions = [
  { label: '销售合同', value: 'sales' },
  { label: '采购合同', value: 'purchase' },
  { label: '服务合同', value: 'service' },
  { label: '租赁合同', value: 'lease' },
  { label: '技术合同', value: 'tech' },
];
const contractStatusOptions = [
  { label: '草稿', value: '0' },
  { label: '审批中', value: '1' },
  { label: '已生效', value: '2' },
  { label: '已终止', value: '3' },
  { label: '已归档', value: '4' },
];
const riskLevelOptions = [
  { label: '低风险', value: '0' },
  { label: '中风险', value: '1' },
  { label: '高风险', value: '2' },
];
const performStatusOptions = [
  { label: '未开始', value: '0' },
  { label: '履约中', value: '1' },
  { label: '已完成', value: '2' },
  { label: '已终止', value: '3' },
];
const contractSourceOptions = [
  { label: '招投标', value: 'bid' },
  { label: '商务谈判', value: 'negotiation' },
  { label: '续签', value: 'renew' },
  { label: '框架协议', value: 'framework' },
];
const paymentMethodOptions = [
  { label: '银行转账', value: 'transfer' },
  { label: '承兑汇票', value: 'acceptance' },
  { label: '分期付款', value: 'installment' },
];
const paymentCycleOptions = [
  { label: '一次性', value: 'once' },
  { label: '按月', value: 'monthly' },
  { label: '按季', value: 'quarterly' },
  { label: '按年', value: 'yearly' },
];
const invoiceTypeOptions = [
  { label: '增值税专票', value: 'special' },
  { label: '增值税普票', value: 'normal' },
  { label: '电子发票', value: 'electronic' },
];
const acceptMethodOptions = [
  { label: '分阶段验收', value: 'phase' },
  { label: '到货验收', value: 'delivery' },
  { label: '服务验收', value: 'service' },
];

const contractStatusSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'attention',
  '2': 'positive',
  '3': 'risk',
  '4': 'special',
};
const riskSemantic: Record<string, BaseSemantic> = {
  '0': 'positive',
  '1': 'attention',
  '2': 'risk',
};
const performSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'info',
  '2': 'positive',
  '3': 'risk',
};

function labelOf(options: { label: string; value: string }[], value?: string) {
  return options.find((o) => o.value === value)?.label ?? value ?? '-';
}

function money(value?: number) {
  if (value === null || value === undefined) return '-';
  return `¥ ${Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
  })}`;
}

function percent(value?: number) {
  if (value === null || value === undefined) return '-';
  return `${Number(value)}%`;
}

onMounted(async () => {
  const id = Number(route.query.id);
  if (!id) {
    message.warning('缺少合同ID,请从列表进入');
    router.push('/demo/form');
    return;
  }
  loading.value = true;
  try {
    detail.value = (await getTestContractDetailApi(id)) ?? null;
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button type="primary" @click="router.push('/demo/form')">
        返回列表
      </Button>
      <span class="base-action-bar__tip">
        {{
          detail ? `${detail.contractNo} · ${detail.contractName}` : '合同详情'
        }}
      </span>
    </div>

    <Spin :spinning="loading">
      <template v-if="detail">
        <Descriptions
          bordered
          class="mb-4"
          :column="3"
          size="small"
          title="基本信息"
        >
          <DescriptionsItem label="合同编号">
            {{ detail.contractNo }}
          </DescriptionsItem>
          <DescriptionsItem label="合同名称">
            {{ detail.contractName }}
          </DescriptionsItem>
          <DescriptionsItem label="合同类型">
            {{ labelOf(contractTypeOptions, detail.contractType) }}
          </DescriptionsItem>
          <DescriptionsItem label="合同状态">
            <BaseStatusTag
              :semantic="
                contractStatusSemantic[detail.contractStatus ?? '0'] ??
                'neutral'
              "
              :text="labelOf(contractStatusOptions, detail.contractStatus)"
            />
          </DescriptionsItem>
          <DescriptionsItem label="合同来源">
            {{ labelOf(contractSourceOptions, detail.contractSource) }}
          </DescriptionsItem>
          <DescriptionsItem label="关联项目">
            {{ detail.projectName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="对方单位">
            {{ detail.partnerName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="对方联系人">
            {{ detail.partnerContact || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="对方电话">
            {{ detail.partnerPhone || '-' }}
          </DescriptionsItem>
        </Descriptions>

        <Descriptions
          bordered
          class="mb-4"
          :column="3"
          size="small"
          title="签约信息"
        >
          <DescriptionsItem label="签订日期">
            {{ detail.signDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="生效日期">
            {{ detail.effectiveDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="到期日期">
            {{ detail.expireDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="签约部门">
            {{ detail.signDeptName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="签约人">
            {{ detail.signerName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="联系电话">
            {{ detail.contactPhone || '-' }}
          </DescriptionsItem>
        </Descriptions>

        <Descriptions
          bordered
          class="mb-4"
          :column="3"
          size="small"
          title="金额条款"
        >
          <DescriptionsItem label="合同金额">
            {{ money(detail.amount) }}
          </DescriptionsItem>
          <DescriptionsItem label="税率">
            {{ percent(detail.taxRate) }}
          </DescriptionsItem>
          <DescriptionsItem label="含税金额">
            {{ money(detail.taxAmount) }}
          </DescriptionsItem>
          <DescriptionsItem label="付款方式">
            {{ labelOf(paymentMethodOptions, detail.paymentMethod) }}
          </DescriptionsItem>
          <DescriptionsItem label="付款周期">
            {{ labelOf(paymentCycleOptions, detail.paymentCycle) }}
          </DescriptionsItem>
          <DescriptionsItem label="发票类型">
            {{ labelOf(invoiceTypeOptions, detail.invoiceType) }}
          </DescriptionsItem>
          <DescriptionsItem label="首付款比例">
            {{ percent(detail.firstPaymentRatio) }}
          </DescriptionsItem>
          <DescriptionsItem label="质保金比例">
            {{ percent(detail.warrantyRatio) }}
          </DescriptionsItem>
          <DescriptionsItem label="验收方式">
            {{ labelOf(acceptMethodOptions, detail.acceptMethod) }}
          </DescriptionsItem>
        </Descriptions>

        <Descriptions
          bordered
          class="mb-4"
          :column="3"
          size="small"
          title="履约与归档"
        >
          <DescriptionsItem label="履约状态">
            <BaseStatusTag
              :semantic="
                performSemantic[detail.performStatus ?? '0'] ?? 'neutral'
              "
              :text="labelOf(performStatusOptions, detail.performStatus)"
            />
          </DescriptionsItem>
          <DescriptionsItem label="履约负责人">
            {{ detail.performUserName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="风险等级">
            <BaseStatusTag
              :semantic="riskSemantic[detail.riskLevel ?? '0'] ?? 'neutral'"
              :text="labelOf(riskLevelOptions, detail.riskLevel)"
            />
          </DescriptionsItem>
          <DescriptionsItem label="归档编号">
            {{ detail.archiveNo || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="归档日期">
            {{ detail.archiveDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="是否续签">
            {{ detail.renewFlag === '1' ? '是' : '否' }}
          </DescriptionsItem>
          <DescriptionsItem label="续签提醒日期">
            {{ detail.renewRemindDate || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="附件说明" :span="2">
            {{ detail.attachmentDesc || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="备注" :span="3">
            {{ detail.remark || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="创建人">
            {{ detail.createByName || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="创建时间">
            {{ detail.createTime || '-' }}
          </DescriptionsItem>
        </Descriptions>
      </template>
    </Spin>
  </BasePage>
</template>
