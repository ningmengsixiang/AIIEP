import { requestClient } from '#/api/request';

export interface DictDataItem {
  cssClass?: string;
  dictLabel: string;
  dictValue: string;
  isDefault?: string;
  listClass?: string;
}

/**
 * 按字典类型取字典项(RuoYi: GET /system/dict/data/type/{dictType})
 * 数据在 body.data 中
 */
export async function getDictsApi(dictType: string) {
  const res = await requestClient.get<{ data?: DictDataItem[] }>(
    `/system/dict/data/type/${dictType}`,
  );
  return res.data ?? [];
}

/** 字典项 → 下拉选项 */
export function toOptions(list: DictDataItem[]) {
  return list.map((item) => ({
    label: item.dictLabel,
    value: item.dictValue,
  }));
}

/** 字典值 → 显示名(未命中返回原值,不把未知显示成正常) */
export function dictLabel(
  list: DictDataItem[],
  value: null | string | undefined,
) {
  if (value === null || value === undefined || value === '') return '-';
  return list.find((item) => item.dictValue === value)?.dictLabel ?? value;
}
