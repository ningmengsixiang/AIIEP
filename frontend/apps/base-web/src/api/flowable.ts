import { requestClient } from '#/api/request';

interface PageQuery {
  currentPage: number;
  pageSize: number;
}

/** 流程模型 */
export interface FlowModel {
  category?: string;
  createTime?: string;
  deployed?: boolean;
  id: string;
  key: string;
  lastUpdateTime?: string;
  name?: string;
  version?: number;
}

/** 流程定义 */
export interface FlowDefinition {
  category?: string;
  deploymentId: string;
  id: string;
  key: string;
  name?: string;
  suspended: boolean;
  version: number;
}

/** 流程实例 */
export interface FlowInstance {
  businessKey?: string;
  /** 运行中实例的当前流程节点名称(并行节点以「、」连接) */
  currentNodeName?: string;
  deleteReason?: string;
  endTime?: string;
  id: string;
  name?: string;
  processDefinitionKey?: string;
  processDefinitionName?: string;
  processDefinitionVersion?: number;
  startTime?: string;
  startUserId?: string;
}

/** 流程任务 */
export interface FlowTask {
  assignee?: string;
  businessKey?: string;
  createTime?: string;
  delegationState?: string;
  deleteReason?: string;
  endTime?: string;
  id: string;
  name?: string;
  owner?: string;
  processDefinitionId?: string;
  processDefinitionName?: string;
  processInstanceId: string;
  /** 办理结果(已办列表):已完成/已驳回/已流转/终止原因 */
  result?: string;
  startUserId?: string;
  taskDefinitionKey?: string;
}

/** 加签位置 */
export type FlowAddSignPosition = 'after' | 'before';

/** 审批记录消息 */
export interface FlowTimelineMessage {
  message?: string;
  time?: string;
  type?: string;
  userId?: string;
}

/** 审批记录行(按任务节点聚合,流程级动态 taskId 为空) */
export interface FlowTimelineRow {
  assignee?: string;
  endTime?: string;
  messages?: FlowTimelineMessage[];
  nodeName?: string;
  startTime?: string;
  status?: string;
  taskId?: null | string;
}

/** 运行态流程图 */
export interface FlowDiagram {
  active: string[];
  endTime?: string;
  finished: string[];
  finishedProcess: boolean;
  xml: string;
}

/** 转办/委派/加签选人结果 */
export interface FlowUserOption {
  nickName?: string;
  userId: string;
}

/** 节点附加业务页签(按当前角色过滤后下发) */
export interface FlowNodeTab {
  editable?: boolean;
  key: string;
  roles?: string[];
}

/** 会签节点当前参与人 */
export interface FlowTaskSigner {
  taskId: string;
  userId?: string;
}

/** 任务详情:活动任务办理模式 / 历史任务只读 */
export interface FlowTaskDetail {
  active: boolean;
  /** 实例当前活动任务ID(抄送按活动任务落库;已结束实例为空) */
  activeTaskId?: null | string;
  /** 当前登录人在此节点开放的操作按钮 */
  allowedActions: string[];
  /** 当前登录人是否可抄送(运行中且为办理人/发起人/管理员) */
  canCc: boolean;
  /** 是否可催办(运行中且为发起人/管理员,不在发起人节点) */
  canRemind: boolean;
  /** 是否可撤回(运行中且为发起人/管理员,本轮尚无审批人办结) */
  canWithdraw: boolean;
  /** 实例当前所在节点名称(并行分支多节点以"、"连接) */
  currentNodeNames?: string;
  instance: FlowInstance;
  /** 当前登录人是否为流程发起人 */
  initiator: boolean;
  /** 当前节点是否为会签(多实例)节点 */
  multiInstance: boolean;
  nodeTabs: FlowNodeTab[];
  /** 当前登录人是否可办理(活动任务且为办理人/候选人/管理员) */
  operable: boolean;
  processDefinitionKey: string;
  /** 节点驳回策略:any 任意历史节点 / previous 上一节点 / initiator 发起人 */
  rejectStrategy: string;
  /** 会签节点全部参与人(仅可办理时会签节点下发) */
  signers: FlowTaskSigner[];
  task: FlowTask;
}

/** 抄送记录(一条对应一名接收人) */
export interface FlowCcItem {
  businessKey?: string;
  content?: string;
  createTime?: string;
  id: number;
  instanceId: string;
  nodeName?: string;
  processName?: string;
  readFlag: string;
  readTime?: string;
  receiver?: string;
  sender?: string;
  taskId?: string;
}

/** 催办通知(一条对应一名接收人) */
export interface FlowNotifyItem {
  businessKey?: string;
  content?: string;
  createTime?: string;
  id: number;
  instanceId: string;
  nodeName?: string;
  processName?: string;
  readFlag: string;
  readTime?: string;
  receiver?: string;
  sender?: string;
}

/** 流程审批附件 */
export interface FlowAttachmentItem {
  businessKey?: string;
  contentType?: string;
  createTime?: string;
  fileName?: string;
  filePath?: string;
  fileSize?: number;
  id: number;
  instanceId: string;
  nodeName?: string;
  processName?: string;
  taskId?: string;
  uploader?: string;
}

/* ------------------------------ 模型 ------------------------------ */

export async function getModelListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<{ rows: FlowModel[]; total: number }>(
    '/flow/model/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        name: formValues?.name || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getModelDetailApi(id: string) {
  const res = await requestClient.get<{ data: FlowModel & { xml: string } }>(
    `/flow/model/${id}`,
  );
  return res.data;
}

export async function createModelApi(data: {
  category?: string;
  key: string;
  name: string;
}) {
  return requestClient.post('/flow/model', data);
}

export async function saveModelApi(data: { id: string; xml: string }) {
  return requestClient.put('/flow/model', data);
}

export async function deployModelApi(id: string) {
  return requestClient.post(`/flow/model/deploy/${id}`);
}

export async function deleteModelApi(id: string) {
  return requestClient.delete(`/flow/model/${id}`);
}

/* ------------------------------ 定义 ------------------------------ */

export async function getDefinitionListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<{
    rows: FlowDefinition[];
    total: number;
  }>('/flow/definition/list', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      name: formValues?.name || undefined,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getDefinitionXmlApi(id: string) {
  const res = await requestClient.get<{
    data: { id: string; name: string; xml: string };
  }>(`/flow/definition/xml/${id}`);
  return res.data;
}

export async function setDefinitionStateApi(id: string, active: boolean) {
  return requestClient.put(`/flow/definition/state/${id}`, null, {
    params: { active },
  });
}

export async function deleteDeploymentApi(deploymentId: string) {
  return requestClient.delete(`/flow/definition/deployment/${deploymentId}`);
}

/* ------------------------------ 实例 ------------------------------ */

export async function getInstanceListApi(
  page: PageQuery,
  formValues: Record<string, any>,
  myOnly = false,
) {
  const res = await requestClient.get<{ rows: FlowInstance[]; total: number }>(
    '/flow/instance/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        finished:
          formValues?.finished === '' || formValues?.finished === undefined
            ? undefined
            : formValues.finished,
        myOnly: myOnly || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

export async function getInstanceDetailApi(id: string) {
  const res = await requestClient.get<{
    data: FlowInstance & { tasks: FlowTask[] };
  }>(`/flow/instance/${id}`);
  return res.data;
}

export async function startInstanceApi(
  definitionId: string,
  dto: {
    businessKey?: string;
    name?: string;
    variables?: Record<string, any>;
  } = {},
) {
  return requestClient.post(`/flow/instance/start/${definitionId}`, dto);
}

export async function deleteInstanceApi(id: string) {
  return requestClient.delete(`/flow/instance/${id}`);
}

/** 撤回:发起人把运行中的流程拉回发起人节点 */
export async function withdrawInstanceApi(id: string, comment?: string) {
  return requestClient.post(`/flow/instance/withdraw/${id}`, null, {
    params: { comment },
  });
}

/** 催办:发起人或管理员提醒当前办理人 */
export async function remindInstanceApi(id: string, message?: string) {
  return requestClient.post(`/flow/instance/remind/${id}`, null, {
    params: { message },
  });
}

/** 运行态流程图(定义 XML + 已完成/进行中节点) */
export async function getInstanceDiagramApi(id: string) {
  const res = await requestClient.get<{ data: { diagram: FlowDiagram } }>(
    `/flow/instance/diagram/${id}`,
  );
  return res.data.diagram;
}

/** 审批记录时间线 */
export async function getInstanceTimelineApi(id: string) {
  const res = await requestClient.get<{ data: { rows: FlowTimelineRow[] } }>(
    `/flow/instance/timeline/${id}`,
  );
  return res.data?.rows ?? [];
}

/* ------------------------------ 任务 ------------------------------ */

export async function getTodoTaskListApi(
  page: PageQuery,
  formValues?: Record<string, any>,
) {
  const res = await requestClient.get<{ rows: FlowTask[]; total: number }>(
    '/flow/task/todo',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        processName: formValues?.processName || undefined,
        startUser: formValues?.startUser || undefined,
        businessKey: formValues?.businessKey || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 任务详情(任务ID或实例ID二选一) */
export async function getTaskDetailApi(query: {
  instanceId?: string;
  taskId?: string;
}) {
  const res = await requestClient.get<{ data: FlowTaskDetail }>(
    '/flow/task/detail',
    { params: query },
  );
  return res.data;
}

export async function getDoneTaskListApi(
  page: PageQuery,
  formValues?: Record<string, any>,
) {
  const res = await requestClient.get<{ rows: FlowTask[]; total: number }>(
    '/flow/task/done',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        processName: formValues?.processName || undefined,
        startUser: formValues?.startUser || undefined,
        businessKey: formValues?.businessKey || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 办理任务(候选任务免签收直接办理) */
export async function completeTaskApi(
  taskId: string,
  dto: { comment?: string; variables?: Record<string, any> } = {},
) {
  return requestClient.post(`/flow/task/complete/${taskId}`, dto);
}

/** 指派(管理员直接分配任务,无需领取) */
export async function assignTaskApi(
  taskId: string,
  dto: { comment?: string; userId: string },
) {
  return requestClient.post(`/flow/task/assign/${taskId}`, dto);
}

/** 转办 */
export async function transferTaskApi(
  taskId: string,
  dto: { comment?: string; userId: string },
) {
  return requestClient.post(`/flow/task/transfer/${taskId}`, dto);
}

/** 委派(处理后退回本人确认) */
export async function delegateTaskApi(
  taskId: string,
  dto: { comment?: string; userId: string },
) {
  return requestClient.post(`/flow/task/delegate/${taskId}`, dto);
}

/** 加签(前加签/后加签;会签节点动态追加会签人) */
export async function addSignTaskApi(
  taskId: string,
  dto: { comment?: string; position: FlowAddSignPosition; userId: string },
) {
  return requestClient.post(`/flow/task/addSign/${taskId}`, dto);
}

/** 减签(会签节点动态移除参与人) */
export async function removeSignTaskApi(
  taskId: string,
  dto: { comment?: string; userId: string },
) {
  return requestClient.post(`/flow/task/removeSign/${taskId}`, dto);
}

/** 可驳回的目标节点(本人办理过的历史节点) */
export async function getRejectNodesApi(taskId: string) {
  const res = await requestClient.get<{
    data: { rows: { activityId: string; name: string }[] };
  }>(`/flow/task/rejectNodes/${taskId}`);
  return res.data?.rows ?? [];
}

/** 驳回(拉回目标节点,并行分支一并收回) */
export async function rejectTaskApi(
  taskId: string,
  dto: { comment?: string; targetActivityId: string },
) {
  return requestClient.post(`/flow/task/reject/${taskId}`, dto);
}

/** 转办/委派/加签选人(按登录名搜索正常用户) */
export async function getTaskUsersApi(keyword?: string) {
  const res = await requestClient.get<{ data: { rows: FlowUserOption[] } }>(
    '/flow/task/users',
    { params: { keyword } },
  );
  return res.data?.rows ?? [];
}

/* ------------------------------ 抄送 ------------------------------ */

/** 发送抄送(办理人/发起人/管理员) */
export async function sendCcApi(
  taskId: string,
  dto: { content?: string; receivers: string[] },
) {
  return requestClient.post(`/flow/task/cc/${taskId}`, dto);
}

/** 我的抄送列表 */
export async function getMyCcListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<{ rows: FlowCcItem[]; total: number }>(
    '/flow/cc/my',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        readFlag:
          formValues?.readFlag === '' || formValues?.readFlag === undefined
            ? undefined
            : formValues.readFlag,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 未读抄送数量 */
export async function getCcUnreadCountApi() {
  const res = await requestClient.get<{ data: { count: number } }>(
    '/flow/cc/unreadCount',
  );
  return res.data?.count ?? 0;
}

/** 标记抄送已读 */
export async function markCcReadApi(ids: number[]) {
  return requestClient.put(`/flow/cc/read/${ids.join(',')}`);
}

/* ------------------------------ 消息(催办) ------------------------------ */

/** 我的消息列表(催办通知) */
export async function getMyNotifyListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<{
    rows: FlowNotifyItem[];
    total: number;
  }>('/flow/notify/my', {
    params: {
      pageNum: page.currentPage,
      pageSize: page.pageSize,
      readFlag:
        formValues?.readFlag === '' || formValues?.readFlag === undefined
          ? undefined
          : formValues.readFlag,
    },
  });
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 未读消息数量 */
export async function getNotifyUnreadCountApi() {
  const res = await requestClient.get<{ data: { count: number } }>(
    '/flow/notify/unreadCount',
  );
  return res.data?.count ?? 0;
}

/** 标记消息已读 */
export async function markNotifyReadApi(ids: number[]) {
  return requestClient.put(`/flow/notify/read/${ids.join(',')}`);
}

/* ------------------------------ 附件 ------------------------------ */

/** 实例附件列表 */
export async function getAttachmentListApi(instanceId: string) {
  const res = await requestClient.get<{
    data: { rows: FlowAttachmentItem[] };
  }>(`/flow/attachment/list/${instanceId}`);
  return res.data?.rows ?? [];
}

/** 上传附件到当前任务(写入审批记录) */
export async function uploadAttachmentApi(taskId: string, file: File) {
  const formData = new FormData();
  formData.append('file', file);
  return requestClient.post(`/flow/attachment/upload/${taskId}`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
}

/** 下载附件(返回 Blob) */
export async function downloadAttachmentApi(id: number) {
  return requestClient.download<Blob>(`/flow/attachment/download/${id}`);
}

/** 删除附件(上传人或管理员) */
export async function deleteAttachmentApi(ids: number[]) {
  return requestClient.delete(`/flow/attachment/${ids.join(',')}`);
}
