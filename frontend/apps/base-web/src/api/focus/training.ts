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

/** 关卡库条目（focus_level，F5.1） */
export interface FocusLevel {
  ageRange?: string;
  assetVersion?: string;
  createTime?: string;
  difficulty?: string;
  dimensionName?: string;
  dimensions?: string;
  durationSec?: number;
  gameType?: string;
  id: number | string;
  levelCode: string;
  levelName: string;
  playDesc?: string;
  remark?: string;
  sortOrder?: number;
  status: string;
  updateTime?: string;
}

/** 关卡新增 / 修改入参 */
export interface FocusLevelForm {
  ageRange?: string;
  assetVersion?: string;
  difficulty?: string;
  dimensions?: string;
  durationSec?: number;
  gameType?: string;
  id?: number | string;
  levelCode: string;
  levelName: string;
  playDesc?: string;
  remark?: string;
  sortOrder?: number;
  status?: string;
}

/** 训练计划项（focus_training_plan，F5.1） */
export interface FocusTrainingPlanItem {
  activityDesc?: string;
  changeFlag?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  endDate?: string;
  execStatus?: string;
  goalDesc?: string;
  goalId?: number | string;
  goalType?: string;
  id: number | string;
  implementerId?: number | string;
  implementerName?: string;
  levelCode?: string;
  levelId?: number | string;
  levelName?: string;
  minutes?: number;
  place?: string;
  planId?: number | string;
  planItemNo?: string;
  planNo?: string;
  planType?: string;
  planVersion?: number;
  remark?: string;
  startDate?: string;
  status?: string;
  updateTime?: string;
  weeklyTimes?: number;
}

/** 训练计划项新增 / 修改入参 */
export interface FocusTrainingPlanForm {
  activityDesc?: string;
  endDate: string;
  goalId: number | string;
  id?: number | string;
  implementerId?: number | string;
  levelId?: number | string;
  minutes: number;
  place?: string;
  planId?: number | string;
  remark?: string;
  startDate: string;
  weeklyTimes: number;
}

/** 目标变更确认入参（keep / replace / void） */
export interface FocusTrainingPlanResolveForm {
  action: string;
  implementerId?: number | string;
  levelId?: number | string;
  minutes?: number;
  newGoalId?: number | string;
  place?: string;
  remark?: string;
  startDate?: string;
  endDate?: string;
  weeklyTimes?: number;
}

/** 排课记录（focus_schedule，F5.2） */
export interface FocusSchedule {
  activityDesc?: string;
  attendance?: string;
  checkTime?: string;
  childId?: number | string;
  childName?: string;
  childNo?: string;
  createTime?: string;
  deptId?: number | string;
  endTime?: string;
  goalDesc?: string;
  id: number | string;
  implementerId?: number | string;
  implementerName?: string;
  levelId?: number | string;
  levelName?: string;
  place?: string;
  planDate?: string;
  planItemId?: number | string;
  planItemNo?: string;
  remark?: string;
  sessionId?: string;
  startTime?: string;
  updateTime?: string;
}

/** 排课周视图 */
export interface FocusScheduleWeek {
  checkedCount?: number;
  items: FocusSchedule[];
  presentCount?: number;
  total?: number;
  weekEnd?: string;
  weekStart?: string;
}

/** 排课新增 / 修改入参 */
export interface FocusScheduleForm {
  childId?: number | string;
  endTime: string;
  id?: number | string;
  implementerId?: number | string;
  place?: string;
  planDate: string;
  planItemId?: number | string;
  remark?: string;
  startTime: string;
}

/** 考勤登记入参 */
export interface FocusScheduleAttendanceForm {
  attendance: string;
  sessionId?: string;
}

/** 关卡库列表 GET /focus/config/level */
export async function getFocusLevelListApi(params?: {
  difficulty?: string;
  gameType?: string;
  keyword?: string;
  status?: string;
}) {
  const res = await requestClient.get<{ data?: FocusLevel[] }>(
    '/focus/config/level',
    { params },
  );
  return res.data ?? [];
}

/** 新增关卡 POST /focus/config/level */
export async function addFocusLevelApi(data: FocusLevelForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/config/level',
    data,
  );
  return res.data;
}

/** 修改关卡 PUT /focus/config/level */
export async function updateFocusLevelApi(data: FocusLevelForm) {
  return requestClient.put('/focus/config/level', data);
}

/** 关卡上下架 PUT /focus/config/level/{id}/status */
export async function changeFocusLevelStatusApi(
  id: number | string,
  status: string,
) {
  return requestClient.put(`/focus/config/level/${id}/status`, { status });
}

/** 训练计划项分页列表 GET /focus/training-plan/list */
export async function getFocusTrainingPlanListApi(
  page: PageQuery,
  formValues: Record<string, any>,
) {
  const res = await requestClient.get<PlusListResult<FocusTrainingPlanItem>>(
    '/focus/training-plan/list',
    {
      params: {
        pageNum: page.currentPage,
        pageSize: page.pageSize,
        childId: formValues?.childId || undefined,
        planId: formValues?.planId || undefined,
        status: formValues?.status || undefined,
        execStatus: formValues?.execStatus || undefined,
        changeFlag: formValues?.changeFlag || undefined,
        keyword: formValues?.keyword || undefined,
        implementerId: formValues?.implementerId || undefined,
      },
    },
  );
  return { items: res.rows ?? [], total: res.total ?? 0 };
}

/** 新增训练计划项 POST /focus/training-plan */
export async function addFocusTrainingPlanApi(data: FocusTrainingPlanForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/training-plan',
    data,
  );
  return res.data;
}

/** 修改训练计划项 PUT /focus/training-plan */
export async function updateFocusTrainingPlanApi(data: FocusTrainingPlanForm) {
  return requestClient.put('/focus/training-plan', data);
}

/** 停用训练计划项 POST /focus/training-plan/{id}/disable */
export async function disableFocusTrainingPlanApi(id: number | string) {
  return requestClient.post(`/focus/training-plan/${id}/disable`);
}

/** 目标变更确认 POST /focus/training-plan/{id}/resolve-change */
export async function resolveFocusTrainingPlanChangeApi(
  id: number | string,
  data: FocusTrainingPlanResolveForm,
) {
  return requestClient.post(`/focus/training-plan/${id}/resolve-change`, data);
}

/** 排课周视图 GET /focus/schedule/week */
export async function getFocusScheduleWeekApi(params?: {
  deptId?: number | string;
  implementerId?: number | string;
  start?: string;
}) {
  const res = await requestClient.get<{ data?: FocusScheduleWeek }>(
    '/focus/schedule/week',
    { params },
  );
  return (
    res.data ?? {
      checkedCount: 0,
      items: [],
      presentCount: 0,
      total: 0,
    }
  );
}

/** 新增排课 POST /focus/schedule */
export async function addFocusScheduleApi(data: FocusScheduleForm) {
  const res = await requestClient.post<{ data?: number | string }>(
    '/focus/schedule',
    data,
  );
  return res.data;
}

/** 修改排课 PUT /focus/schedule */
export async function updateFocusScheduleApi(data: FocusScheduleForm) {
  return requestClient.put('/focus/schedule', data);
}

/** 登记考勤 PUT /focus/schedule/{id}/attendance */
export async function recordFocusScheduleAttendanceApi(
  id: number | string,
  data: FocusScheduleAttendanceForm,
) {
  return requestClient.put(`/focus/schedule/${id}/attendance`, data);
}
