import { requestClient } from '#/api/request';

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

/** 采购申请 */
export interface PurchaseRequest {
  /** 预算校对人用户ID */
  budgetCheckBy?: string;
  /** 预算校对人昵称(后端按用户ID解析) */
  budgetCheckName?: string;
  budgetCheckTime?: string;
  budgetOpinion?: string;
  amount?: number;
  applicantId?: number;
  applicantName?: string;
  category?: string;
  createBy?: string;
  createTime?: string;
  deptName?: string;
  editable?: boolean;
  /** 当前流程节点名称(审批中单据的状态列展示) */
  currentNodeName?: string;
  /** 当前登录人可办理的流程任务ID(列表"处理"入口) */
  handleTaskId?: string;
  id?: number;
  processInstanceId?: string;
  reason?: string;
  remark?: string;
  requestNo?: string;
  status?: string;
  supplier?: string;
  title?: string;
  updateTime?: string;
}

export async function getPurchaseListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<{
    rows: PurchaseRequest[];
    total: number;
  }>('/business/purchase/list', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      requestNo: formValues?.requestNo || undefined,
      title: formValues?.title || undefined,
      category: formValues?.category || undefined,
      status: formValues?.status || undefined,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 按单号查询(流程任务详情业务页签加载单据,退回至发起人时带可编辑标记) */
export async function getPurchaseByNoApi(requestNo: string) {
  const res = await requestClient.get<{ data: PurchaseRequest }>(
    `/business/purchase/by-no/${requestNo}`,
  );
  return res.data;
}

export async function addPurchaseApi(data: PurchaseRequest) {
  return requestClient.post('/business/purchase', data);
}

export async function updatePurchaseApi(data: PurchaseRequest) {
  return requestClient.put('/business/purchase', data);
}

export async function deletePurchaseApi(ids: number[]) {
  return requestClient.delete(`/business/purchase/${ids.join(',')}`);
}

/** 提交:发起审批流程 */
export async function submitPurchaseApi(id: number) {
  return requestClient.post(`/business/purchase/submit/${id}`);
}

/** 重新提交:流程停在发起人节点时保存并重回审批链 */
export async function resubmitPurchaseApi(id: number, data: PurchaseRequest) {
  return requestClient.post(`/business/purchase/resubmit/${id}`, data);
}

/** 保存预算核减意见(预算校验页签可写时,同步写入审批记录) */
export async function saveBudgetApi(
  id: number,
  data: { budgetOpinion: string },
) {
  return requestClient.put(`/business/purchase/budget/${id}`, data);
}
