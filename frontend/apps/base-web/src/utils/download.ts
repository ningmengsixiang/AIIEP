import { message } from 'ant-design-vue';

import { baseRequestClient } from '#/api/request';

/**
 * 下载并保存文件(RuoYi 导出/代码生成 zip/oss 下载)。
 * 失败时后端返回 JSON 错误体而非文件,先检测再保存。
 */
export async function downloadFile(
  url: string,
  filename: string,
  options?: {
    method?: 'GET' | 'POST';
    params?: Record<string, any>;
  },
) {
  const blob = await baseRequestClient.download<Blob>(url, {
    method: options?.method ?? 'GET',
    params: options?.params,
  });
  if (blob.type === 'application/json') {
    const json = JSON.parse(await blob.text());
    message.error(json.msg || '下载失败');
    throw new Error(json.msg || '下载失败');
  }
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = filename;
  link.click();
  URL.revokeObjectURL(link.href);
}
