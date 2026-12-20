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

export interface GenTable {
  businessName?: string;
  className?: string;
  columns?: GenTableColumn[];
  createTime?: string;
  dataName?: string;
  functionAuthor?: string;
  functionName?: string;
  genPath?: string;
  genType?: string;
  moduleName?: string;
  options?: string;
  packageName?: string;
  parentMenuId?: number;
  parentMenuName?: string;
  remark?: string;
  subTableFkName?: string;
  subTableName?: string;
  tableComment?: string;
  tableId: number | string;
  tableName?: string;
  tplCategory?: string;
  treeCode?: string;
  treeName?: string;
  treeParentCode?: string;
  updateTime?: string;
}

export interface GenTableColumn {
  columnComment?: string;
  columnId?: number;
  columnName?: string;
  columnType?: string;
  dictType?: string;
  htmlType?: string;
  isEdit?: string;
  isIncrement?: string;
  isInsert?: string;
  isList?: string;
  isPk?: string;
  isQuery?: string;
  isRequired?: string;
  javaField?: string;
  javaType?: string;
  queryType?: string;
  sort?: number;
  tableId?: number;
}

/** 已导入的生成表列表 GET /tool/gen/list */
export async function getGenListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<GenTable>>(
    '/tool/gen/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        tableName: formValues?.tableName || undefined,
        tableComment: formValues?.tableComment || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 生成表详情(含字段与全部表) GET /tool/gen/{tableId} */
export async function getGenDetailApi(tableId: number | string) {
  const res = await requestClient.get<{
    data?: {
      info?: GenTable;
      rows?: GenTableColumn[];
      tables?: GenTable[];
    };
  }>(`/tool/gen/${tableId}`);
  const detail = res.data ?? {};
  return {
    info: detail.info ?? ({} as GenTable),
    rows: detail.rows ?? [],
    tables: detail.tables ?? [],
  };
}

/** 数据库表列表(未导入) GET /tool/gen/db/list */
export async function getDbTableListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<GenTable>>(
    '/tool/gen/db/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        dataName: formValues?.dataName || undefined,
        tableName: formValues?.tableName || undefined,
        tableComment: formValues?.tableComment || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 数据源名称列表 GET /tool/gen/getDataNames */
export async function getGenDataNamesApi() {
  const res = await requestClient.get<{ data?: string[] }>(
    '/tool/gen/getDataNames',
  );
  return res.data ?? [];
}

/** 导入表结构 POST /tool/gen/importTable(参数型) */
export function importGenTableApi(tables: string[], dataName: string) {
  return requestClient.post('/tool/gen/importTable', null, {
    params: { tables: tables.join(','), dataName },
  });
}

/** 修改生成配置 PUT /tool/gen */
export function updateGenTableApi(data: Record<string, any>) {
  return requestClient.put('/tool/gen', data);
}

/** 删除生成表 DELETE /tool/gen/{tableIds} */
export function deleteGenTableApi(tableIds: (number | string)[]) {
  return requestClient.delete(`/tool/gen/${tableIds.join(',')}`);
}

/** 预览代码 GET /tool/gen/preview/{tableId},返回 文件路径→代码 映射 */
export async function previewGenApi(tableId: number | string) {
  const res = await requestClient.get<{ data?: Record<string, string> }>(
    `/tool/gen/preview/${tableId}`,
  );
  return res.data ?? {};
}

/** 同步数据库结构 GET /tool/gen/synchDb/{tableId} */
export function synchDbApi(tableId: number | string) {
  return requestClient.get(`/tool/gen/synchDb/${tableId}`);
}

/** 表字段列表 GET /tool/gen/column/{tableId} */
export async function getGenColumnsApi(tableId: number | string) {
  const res = await requestClient.get<PlusListResult<GenTableColumn>>(
    `/tool/gen/column/${tableId}`,
  );
  return res.rows ?? [];
}
