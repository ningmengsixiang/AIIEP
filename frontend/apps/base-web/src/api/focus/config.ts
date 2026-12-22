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

/** 目标库条目（focus_goal_library，F4.4 / F12.3） */
export interface FocusGoalLibrary {
  ageRange: string;
  baselineHint?: string;
  createTime?: string;
  difficulty: string;
  dimensionCode: string;
  /** 维度名称（后端关联填充，只读） */
  dimensionName?: string;
  goalDesc: string;
  id: number | string;
  measureFreq: string;
  measureMethod: string;
  sortOrder?: number;
  status: string;
  targetHint?: string;
  updateTime?: string;
}

/** 目标库新增 / 修改入参 */
export interface FocusGoalLibraryForm {
  ageRange: string;
  baselineHint?: string;
  difficulty: string;
  dimensionCode: string;
  goalDesc: string;
  id?: number | string;
  measureFreq: string;
  measureMethod: string;
  sortOrder?: number;
  status?: string;
  targetHint?: string;
}

/** 模板配置（focus_template，F4.12 / F12.3） */
export interface FocusTemplate {
  contentJson: string;
  createTime?: string;
  id: number | string;
  lockedFieldList?: string[];
  /** 逗号分隔的强制字段（locked_fields） */
  lockedFields?: string;
  sectionCount?: number;
  status: string;
  tplName: string;
  tplType: string;
  tplTypeName?: string;
  updateTime?: string;
  version: string;
}

/** 模板新增 / 修改入参 */
export interface FocusTemplateForm {
  contentJson: string;
  id?: number | string;
  lockedFields?: string;
  status?: string;
  tplName: string;
  tplType: string;
  version: string;
}

/** 目标库列表 GET /focus/config/goal-library */
export async function getFocusGoalLibraryListApi(params?: {
  ageRange?: string;
  difficulty?: string;
  dimensionCode?: string;
  keyword?: string;
  status?: string;
}) {
  const res = await requestClient.get<{ data?: FocusGoalLibrary[] }>(
    '/focus/config/goal-library',
    { params },
  );
  return res.data ?? [];
}

/** 新增目标库条目 POST /focus/config/goal-library */
export async function addFocusGoalLibraryApi(data: FocusGoalLibraryForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/goal-library',
    data,
  );
  return res.data;
}

/** 修改目标库条目 PUT /focus/config/goal-library */
export async function updateFocusGoalLibraryApi(data: FocusGoalLibraryForm) {
  return requestClient.put('/focus/config/goal-library', data);
}

/** 删除目标库条目（逻辑删除） DELETE /focus/config/goal-library/{id} */
export async function removeFocusGoalLibraryApi(id: number | string) {
  return requestClient.delete(`/focus/config/goal-library/${id}`);
}

/** 模板列表 GET /focus/config/template */
export async function getFocusTemplateListApi(params?: {
  keyword?: string;
  status?: string;
  tplType?: string;
}) {
  const res = await requestClient.get<{ data?: FocusTemplate[] }>(
    '/focus/config/template',
    { params },
  );
  return res.data ?? [];
}

/** 新增模板 POST /focus/config/template（同类型版本唯一，强制字段不可缺失） */
export async function addFocusTemplateApi(data: FocusTemplateForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/template',
    data,
  );
  return res.data;
}

/** 修改模板 PUT /focus/config/template（类型/版本/强制字段不可改，章节须保留全部强制字段） */
export async function updateFocusTemplateApi(data: FocusTemplateForm) {
  return requestClient.put('/focus/config/template', data);
}

/** 训练科目库（focus_subject） */
export interface FocusSubject {
  ageRange?: string;
  category: string;
  createTime?: string;
  description?: string;
  dimensionCodes?: string;
  id: number | string;
  sortOrder?: number;
  status: string;
  subjectCode: string;
  subjectName: string;
  updateTime?: string;
}

export interface FocusSubjectForm {
  ageRange?: string;
  category: string;
  description?: string;
  dimensionCodes?: string;
  id?: number | string;
  sortOrder?: number;
  status?: string;
  subjectCode: string;
  subjectName: string;
}

/** 训练工具库（focus_train_tool） */
export interface FocusTrainTool {
  createTime?: string;
  id: number | string;
  playGuide?: string;
  sortOrder?: number;
  status: string;
  subjectCode: string;
  toolCode: string;
  toolName: string;
  trainHint?: string;
  updateTime?: string;
}

export interface FocusTrainToolForm {
  id?: number | string;
  playGuide?: string;
  sortOrder?: number;
  status?: string;
  subjectCode: string;
  toolCode: string;
  toolName: string;
  trainHint?: string;
}

export async function getFocusSubjectListApi(params?: {
  keyword?: string;
  status?: string;
}) {
  const res = await requestClient.get<{ data?: FocusSubject[] }>(
    '/focus/config/subject',
    { params },
  );
  return res.data ?? [];
}

export async function addFocusSubjectApi(data: FocusSubjectForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/subject',
    data,
  );
  return res.data;
}

export async function updateFocusSubjectApi(data: FocusSubjectForm) {
  return requestClient.put('/focus/config/subject', data);
}

export async function changeFocusSubjectStatusApi(
  id: number | string,
  status: string,
) {
  return requestClient.put(`/focus/config/subject/${id}/status`, { status });
}

export async function getFocusTrainToolListApi(params?: {
  keyword?: string;
  status?: string;
  subjectCode?: string;
}) {
  const res = await requestClient.get<{ data?: FocusTrainTool[] }>(
    '/focus/config/tool',
    { params },
  );
  return res.data ?? [];
}

export async function addFocusTrainToolApi(data: FocusTrainToolForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/tool',
    data,
  );
  return res.data;
}

export async function updateFocusTrainToolApi(data: FocusTrainToolForm) {
  return requestClient.put('/focus/config/tool', data);
}

export async function changeFocusTrainToolStatusApi(
  id: number | string,
  status: string,
) {
  return requestClient.put(`/focus/config/tool/${id}/status`, { status });
}
