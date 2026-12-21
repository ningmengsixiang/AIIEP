import { requestClient } from '#/api/request';

/** 评估任务配置（focus_assess_task） */
export interface FocusAssessTask {
  createTime?: string;
  dimensionCode: string;
  guideText?: string;
  id: number | string;
  levelCode?: string;
  /** 是否已被评估明细引用（被引用后原行不可修改，只能新建版本） */
  referenced?: boolean;
  resultOptions?: string;
  scoreRule?: string;
  sortOrder?: number;
  status: string;
  taskCode: string;
  taskName: string;
  updateTime?: string;
  version: string;
  weight?: number | string;
}

/** 评估维度 + 其下任务（GET /focus/config/dimension/list） */
export interface FocusDimension {
  createTime?: string;
  description?: string;
  dimensionCode: string;
  dimensionName: string;
  id: number | string;
  sortOrder?: number;
  status: string;
  taskCount?: number;
  tasks: FocusAssessTask[];
  updateTime?: string;
}

/** 维度新增 / 修改入参 */
export interface FocusDimensionForm {
  description?: string;
  dimensionCode: string;
  dimensionName: string;
  id?: number | string;
  sortOrder?: number;
  status?: string;
}

/** 评估任务新增 / 修改 / 新建版本入参 */
export interface FocusAssessTaskForm {
  dimensionCode: string;
  guideText?: string;
  id?: number | string;
  levelCode?: string;
  resultOptions?: string;
  scoreRule?: string;
  sortOrder?: number;
  status?: string;
  taskCode: string;
  taskName: string;
  version: string;
  weight?: number;
}

/** 阈值版本（focus_threshold_version） */
export interface FocusThresholdVersion {
  calibrated: string;
  createTime?: string;
  id: number | string;
  rulesJson?: string;
  status: string;
  updateTime?: string;
  versionCode: string;
  versionName?: string;
}

/** 阈值版本新增入参（新建一律未校准） */
export interface FocusThresholdForm {
  rulesJson: string;
  status?: string;
  versionCode: string;
  versionName?: string;
}

/** 维度与任务配置树 GET /focus/config/dimension/list */
export async function getFocusDimensionListApi(params?: {
  keyword?: string;
  status?: string;
}) {
  const res = await requestClient.get<{ data?: FocusDimension[] }>(
    '/focus/config/dimension/list',
    { params },
  );
  return res.data ?? [];
}

/** 新增维度 POST /focus/config/dimension */
export async function addFocusDimensionApi(data: FocusDimensionForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/dimension',
    data,
  );
  return res.data;
}

/** 修改维度 PUT /focus/config/dimension */
export async function updateFocusDimensionApi(data: FocusDimensionForm) {
  return requestClient.put('/focus/config/dimension', data);
}

/** 新增评估任务 / 新建版本 POST /focus/config/task */
export async function addFocusAssessTaskApi(data: FocusAssessTaskForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/task',
    data,
  );
  return res.data;
}

/** 修改评估任务 PUT /focus/config/task（被引用任务后端会拒绝，需新建版本） */
export async function updateFocusAssessTaskApi(data: FocusAssessTaskForm) {
  return requestClient.put('/focus/config/task', data);
}

/** 阈值版本列表 GET /focus/config/threshold/list */
export async function getFocusThresholdListApi() {
  const res = await requestClient.get<{ data?: FocusThresholdVersion[] }>(
    '/focus/config/threshold/list',
  );
  return res.data ?? [];
}

/** 新增阈值版本 POST /focus/config/threshold */
export async function addFocusThresholdApi(data: FocusThresholdForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/threshold',
    data,
  );
  return res.data;
}

/** 标记阈值版本已校准 POST /focus/config/threshold/{id}/calibrate */
export async function calibrateFocusThresholdApi(id: number | string) {
  return requestClient.post(`/focus/config/threshold/${id}/calibrate`);
}
