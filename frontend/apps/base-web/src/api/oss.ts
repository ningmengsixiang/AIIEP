import { requestClient } from '#/api/request';

interface PlusListResult<T> {
  code: number;
  msg?: string;
  rows?: T[];
  total?: number;
}

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

export interface SysOss {
  createByName?: string;
  createTime?: string;
  fileName?: string;
  fileSuffix?: string;
  originalName?: string;
  ossId: number;
  service?: string;
  url?: string;
}

export interface SysOssConfig {
  accessKey?: string;
  accessPolicy?: string;
  bucketName?: string;
  configKey?: string;
  domain?: string;
  endpoint?: string;
  isHttps?: string;
  ossConfigId: number;
  prefix?: string;
  region?: string;
  remark?: string;
  secretKey?: string;
  status?: string;
}

/** 文件列表 GET /resource/oss/list */
export async function getOssListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const [beginTime, endTime] = formValues?.createTime ?? [];
  const res = await requestClient.get<PlusListResult<SysOss>>(
    '/resource/oss/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        fileName: formValues?.fileName || undefined,
        originalName: formValues?.originalName || undefined,
        fileSuffix: formValues?.fileSuffix || undefined,
        service: formValues?.service || undefined,
        'params[beginTime]': beginTime || undefined,
        'params[endTime]': endTime || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 上传 POST /resource/oss/upload(multipart) */
export function uploadOssApi(file: File) {
  return requestClient.upload<{
    data?: { fileName?: string; ossId?: string; url?: string };
  }>('/resource/oss/upload', { file });
}

export function deleteOssApi(ids: number | string) {
  return requestClient.delete(`/resource/oss/${ids}`);
}

/** OSS 配置列表 GET /resource/oss/config/list */
export async function getOssConfigListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<SysOssConfig>>(
    '/resource/oss/config/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        configKey: formValues?.configKey || undefined,
        bucketName: formValues?.bucketName || undefined,
        status: formValues?.status || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getOssConfigDetailApi(ossConfigId: number) {
  const res = await requestClient.get<{ data?: SysOssConfig }>(
    `/resource/oss/config/${ossConfigId}`,
  );
  return res.data;
}

export function addOssConfigApi(data: Record<string, any>) {
  return requestClient.post('/resource/oss/config', data);
}

export function updateOssConfigApi(data: Record<string, any>) {
  return requestClient.put('/resource/oss/config', data);
}

/** status 0=设为主配置(启用),1=停用 */
export function changeOssConfigStatusApi(ossConfigId: number, status: string) {
  return requestClient.put('/resource/oss/config/changeStatus', {
    ossConfigId,
    status,
  });
}

export function deleteOssConfigApi(ids: number | string) {
  return requestClient.delete(`/resource/oss/config/${ids}`);
}
