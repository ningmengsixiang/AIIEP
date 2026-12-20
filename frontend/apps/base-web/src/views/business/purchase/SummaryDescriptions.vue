<script lang="ts" setup>
import type { PurchaseRequest } from '#/api/purchase';

import { Descriptions, DescriptionsItem } from 'ant-design-vue';

import { formatMoney, optionLabel, purchaseCategoryOptions } from './options';

defineProps<{ purchase: PurchaseRequest }>();
</script>

<template>
  <Descriptions bordered :column="2" size="small">
    <DescriptionsItem label="标题" :span="2">
      {{ purchase.title }}
    </DescriptionsItem>
    <DescriptionsItem label="采购类别">
      {{ optionLabel(purchaseCategoryOptions, purchase.category) }}
    </DescriptionsItem>
    <DescriptionsItem label="采购金额">
      {{ formatMoney(purchase.amount) }}
    </DescriptionsItem>
    <DescriptionsItem label="供应商">
      {{ purchase.supplier || '-' }}
    </DescriptionsItem>
    <DescriptionsItem label="申请部门">
      {{ purchase.deptName || '-' }}
    </DescriptionsItem>
    <DescriptionsItem label="申请事由" :span="2">
      {{ purchase.reason || '-' }}
    </DescriptionsItem>
    <DescriptionsItem label="备注" :span="2">
      {{ purchase.remark || '-' }}
    </DescriptionsItem>
  </Descriptions>
</template>
