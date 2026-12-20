import type { BaseSemantic } from '@base/ui-kit';

export const purchaseCategoryOptions = [
  { label: '办公用品', value: 'office' },
  { label: 'IT设备', value: 'it' },
  { label: '软件服务', value: 'software' },
  { label: '市场推广', value: 'marketing' },
  { label: '其他', value: 'other' },
];

export const purchaseStatusOptions = [
  { label: '草稿', value: '0' },
  { label: '审批中', value: '1' },
  { label: '已通过', value: '2' },
  { label: '已终止', value: '3' },
];

export const purchaseStatusSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'attention',
  '2': 'positive',
  '3': 'risk',
};

export function optionLabel(
  options: { label: string; value: string }[],
  value?: string,
) {
  return options.find((o) => o.value === value)?.label ?? value ?? '-';
}

export function formatMoney(value?: number) {
  if (value === null || value === undefined) return '-';
  return `¥ ${Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
  })}`;
}
