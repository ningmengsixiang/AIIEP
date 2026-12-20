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

export interface TestDemo {
  createByName?: string;
  createTime?: string;
  deptId?: number;
  id: number;
  orderNum?: number;
  testKey?: string;
  userId?: number;
  value?: string;
  version?: number;
}

export interface TestTree {
  children?: TestTree[];
  createTime?: string;
  deptId?: number;
  id: number;
  parentId?: number;
  treeName?: string;
  userId?: number;
}

/** 测试单表列表 GET /demo/demo/list */
export async function getTestDemoListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<TestDemo>>(
    '/demo/demo/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        testKey: formValues?.testKey || undefined,
        value: formValues?.value || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getTestDemoDetailApi(id: number) {
  const res = await requestClient.get<{ data?: TestDemo }>(`/demo/demo/${id}`);
  return res.data;
}

export function addTestDemoApi(data: Record<string, any>) {
  return requestClient.post('/demo/demo', data);
}

export function updateTestDemoApi(data: Record<string, any>) {
  return requestClient.put('/demo/demo', data);
}

export function deleteTestDemoApi(ids: number[]) {
  return requestClient.delete(`/demo/demo/${ids.join(',')}`);
}

/** 测试树表列表 GET /demo/tree/list(不分页,平铺返回) */
export async function getTestTreeListApi(params?: Record<string, any>) {
  const res = await requestClient.get<{ data?: TestTree[] }>(
    '/demo/tree/list',
    {
      params: { treeName: params?.treeName || undefined },
    },
  );
  return res.data ?? [];
}

export async function getTestTreeDetailApi(id: number) {
  const res = await requestClient.get<{ data?: TestTree }>(`/demo/tree/${id}`);
  return res.data;
}

export function addTestTreeApi(data: Record<string, any>) {
  return requestClient.post('/demo/tree', data);
}

export function updateTestTreeApi(data: Record<string, any>) {
  return requestClient.put('/demo/tree', data);
}

export function deleteTestTreeApi(ids: number[]) {
  return requestClient.delete(`/demo/tree/${ids.join(',')}`);
}

/* ======================== 测试搜索 ======================== */

export interface TestSearch {
  amount?: number;
  category?: string;
  createByName?: string;
  createTime?: string;
  deptId?: number;
  deptName?: string;
  id: number;
  level?: string;
  region?: string;
  score?: number;
  searchKey: string;
  source?: string;
  status?: string;
  subject: string;
  tags?: string;
  urgent?: string;
  userId?: number;
  userName?: string;
}

/** 测试搜索列表 GET /demo/search/list */
export async function getTestSearchListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<TestSearch>>(
    '/demo/search/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        searchKey: formValues?.searchKey || undefined,
        subject: formValues?.subject || undefined,
        category: formValues?.category || undefined,
        level: formValues?.level || undefined,
        status: formValues?.status || undefined,
        source: formValues?.source || undefined,
        region: formValues?.region || undefined,
        deptId: formValues?.deptId || undefined,
        userId: formValues?.userId || undefined,
        amountMin: formValues?.amountMin ?? undefined,
        amountMax: formValues?.amountMax ?? undefined,
        scoreMin: formValues?.scoreMin ?? undefined,
        urgent: formValues?.urgent || undefined,
        tags: formValues?.tags || undefined,
        beginTime: formValues?.createTimeRange?.[0] || undefined,
        endTime: formValues?.createTimeRange?.[1] || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getTestSearchDetailApi(id: number) {
  const res = await requestClient.get<{ data?: TestSearch }>(
    `/demo/search/${id}`,
  );
  return res.data;
}

export function addTestSearchApi(data: Record<string, any>) {
  return requestClient.post('/demo/search', data);
}

export function updateTestSearchApi(data: Record<string, any>) {
  return requestClient.put('/demo/search', data);
}

export function deleteTestSearchApi(ids: number[]) {
  return requestClient.delete(`/demo/search/${ids.join(',')}`);
}

/* ======================== 测试主从(订单) ======================== */

export interface TestOrderItem {
  amount?: number;
  id?: number;
  orderId?: number;
  price?: number;
  productName: string;
  quantity?: number;
  sort?: number;
  spec?: string;
}

export interface TestOrder {
  createByName?: string;
  createTime?: string;
  id: number;
  items?: TestOrderItem[];
  orderDate?: string;
  orderNo: string;
  remark?: string;
  status?: string;
  supplier?: string;
  title: string;
  totalAmount?: number;
}

/** 测试主从订单列表 GET /demo/order/list */
export async function getTestOrderListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<TestOrder>>(
    '/demo/order/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        orderNo: formValues?.orderNo || undefined,
        title: formValues?.title || undefined,
        status: formValues?.status || undefined,
        beginOrderDate: formValues?.orderDateRange?.[0] || undefined,
        endOrderDate: formValues?.orderDateRange?.[1] || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getTestOrderDetailApi(id: number) {
  const res = await requestClient.get<{ data?: TestOrder }>(
    `/demo/order/${id}`,
  );
  return res.data;
}

export function addTestOrderApi(data: Record<string, any>) {
  return requestClient.post('/demo/order', data);
}

export function updateTestOrderApi(data: Record<string, any>) {
  return requestClient.put('/demo/order', data);
}

export function deleteTestOrderApi(ids: number[]) {
  return requestClient.delete(`/demo/order/${ids.join(',')}`);
}

/* ======================== 测试复杂表单(合同) ======================== */

export interface TestContract {
  acceptMethod?: string;
  amount?: number;
  archiveDate?: string;
  archiveNo?: string;
  attachmentDesc?: string;
  contactPhone?: string;
  contractName: string;
  contractNo: string;
  contractSource?: string;
  contractStatus?: string;
  contractType?: string;
  createByName?: string;
  createTime?: string;
  effectiveDate?: string;
  expireDate?: string;
  firstPaymentRatio?: number;
  id: number;
  invoiceType?: string;
  partnerContact?: string;
  partnerName?: string;
  partnerPhone?: string;
  paymentCycle?: string;
  paymentMethod?: string;
  performStatus?: string;
  performUserId?: number;
  performUserName?: string;
  projectName?: string;
  remark?: string;
  renewFlag?: string;
  renewRemindDate?: string;
  riskLevel?: string;
  signDate?: string;
  signDeptId?: number;
  signDeptName?: string;
  signerName?: string;
  signerUserId?: number;
  taxAmount?: number;
  taxRate?: number;
  warrantyRatio?: number;
}

/** 测试合同列表 GET /demo/contract/list */
export async function getTestContractListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<TestContract>>(
    '/demo/contract/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        contractNo: formValues?.contractNo || undefined,
        contractName: formValues?.contractName || undefined,
        contractType: formValues?.contractType || undefined,
        contractStatus: formValues?.contractStatus || undefined,
        riskLevel: formValues?.riskLevel || undefined,
        partnerName: formValues?.partnerName || undefined,
        beginSignDate: formValues?.signDateRange?.[0] || undefined,
        endSignDate: formValues?.signDateRange?.[1] || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getTestContractDetailApi(id: number) {
  const res = await requestClient.get<{ data?: TestContract }>(
    `/demo/contract/${id}`,
  );
  return res.data;
}

export function addTestContractApi(data: Record<string, any>) {
  return requestClient.post('/demo/contract', data);
}

export function updateTestContractApi(data: Record<string, any>) {
  return requestClient.put('/demo/contract', data);
}

export function deleteTestContractApi(ids: number[]) {
  return requestClient.delete(`/demo/contract/${ids.join(',')}`);
}
