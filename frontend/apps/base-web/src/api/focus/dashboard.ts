import { requestClient } from '#/api/request';

/** 工作台卡片状态色 */
export type FocusWorkbenchTone = 'blue' | 'green' | 'orange' | 'red';

/** 工作台待办 / 提醒条目（F1.7 / T09） */
export interface FocusWorkbenchItem {
  /** 关联儿童ID */
  childId?: number | string;
  /** 关联儿童姓名 */
  childName?: string;
  /** 剩余天数（负数为已过期天数） */
  daysLeft?: number;
  /** 到期日 / 业务日期 */
  dueDate?: string;
  /** 业务主键 */
  id: string;
  /** 直达路径 */
  linkPath?: string;
  /** 状态文案 */
  statusText?: string;
  /** 副标题 */
  subtitle?: string;
  /** 主标题 */
  title: string;
  /** 状态色 */
  tone?: FocusWorkbenchTone;
}

/** 工作台卡片 */
export interface FocusWorkbenchCard {
  /** 空态文案 */
  emptyText?: string;
  /** 分组：待复核 / 待审议 / 待签字 / 待评量 / 待审核 / 到期提醒 */
  group: string;
  /** 卡片说明 */
  hint?: string;
  /** 明细（最多 8 条） */
  items: FocusWorkbenchItem[];
  /** 卡片标识 */
  key: string;
  /** 提醒天数 */
  remindDays?: number;
  /** 卡片状态：normal / dueSoon / expired */
  state?: string;
  /** 卡片状态文案 */
  statusText?: string;
  /** 卡片标题 */
  title: string;
  /** 状态色 */
  tone?: FocusWorkbenchTone;
  /** 总条数 */
  total: number;
  /** 查看全部跳转路径（带筛选参数） */
  viewAllPath?: string;
}

/** 工作台核心指标 */
export interface FocusWorkbenchKpi {
  /** 在册儿童数 */
  childCount: number;
  /** 执行中计划数 */
  activePlanCount: number;
  /** 待完成评估数 */
  openAssessmentCount: number;
  /** 本周训练场次 */
  weekSessionCount: number;
  /** 本周训练分钟数 */
  weekTrainingMinutes: number;
  /** 待办总数 */
  todoTotal: number;
  /** 到期提醒总数 */
  reminderTotal: number;
  /** 已过期数量 */
  overdueTotal: number;
  /** 7 天内到期数量 */
  dueSoonTotal: number;
}

/** 工作台聚合结果 GET /focus/workbench/summary */
export interface FocusWorkbenchSummary {
  /** 核心指标 */
  kpi?: FocusWorkbenchKpi;
  /** 是否机构管理员视角 */
  admin?: boolean;
  /** 卡片列表 */
  cards: FocusWorkbenchCard[];
  /** 当前用户角色标识 */
  roles: string[];
  /** 当前租户编号 */
  tenantId?: string;
}

/** 查询当前登录角色的工作台待办与提醒聚合（需 focus:workbench:view） */
export async function getFocusWorkbenchSummaryApi() {
  const res = await requestClient.get<{ data?: FocusWorkbenchSummary }>(
    '/focus/workbench/summary',
  );
  return (
    res.data ?? {
      cards: [],
      kpi: {
        activePlanCount: 0,
        childCount: 0,
        dueSoonTotal: 0,
        openAssessmentCount: 0,
        overdueTotal: 0,
        reminderTotal: 0,
        todoTotal: 0,
        weekSessionCount: 0,
        weekTrainingMinutes: 0,
      },
      roles: [],
    }
  );
}

/** 机构看板周趋势点（F11.1 / T23） */
export interface FocusDashboardWeeklyPoint {
  attendanceRate?: number | string;
  sessionCount?: number;
  weekEnd?: string;
  weekStart?: string;
}

/** 机构看板 GET /focus/dashboard/org */
export interface FocusDashboardOrg {
  assessmentCompletionRate?: number | string;
  attendanceRate?: number | string;
  childCount?: number;
  generatedAt?: string;
  goalAchievementRate?: number | string;
  iepCoverageRate?: number | string;
  monthServiceCount?: number;
  orgName?: string;
  reportSignedCount?: number;
  rescueActiveCount?: number;
  settlementPendingCount?: number;
  weekEnd?: string;
  weekStart?: string;
  weekTrainingCount?: number;
  weeklyTrend: FocusDashboardWeeklyPoint[];
}

/** 教师工作量明细 */
export interface FocusTeacherWorkload {
  assessmentCount?: number;
  attendanceRate?: number | string;
  childCount?: number;
  nickName?: string;
  reportCount?: number;
  roleNames?: string;
  sessionCount?: number;
  totalMinutes?: number;
  userId?: number | string;
  userName?: string;
}

/** 教师工作量 GET /focus/dashboard/workload */
export interface FocusDashboardWorkload {
  avgMinutesPerTeacher?: number | string;
  avgSessionsPerTeacher?: number | string;
  from?: string;
  generatedAt?: string;
  teacherCount?: number;
  teachers: FocusTeacherWorkload[];
  to?: string;
  totalMinutes?: number;
  totalSessionCount?: number;
}

export async function getFocusDashboardOrgApi() {
  const res = await requestClient.get<{ data?: FocusDashboardOrg }>(
    '/focus/dashboard/org',
  );
  return res.data ?? { weeklyTrend: [] };
}

export async function getFocusDashboardWorkloadApi(params?: {
  from?: string;
  to?: string;
  userId?: number | string;
}) {
  const res = await requestClient.get<{ data?: FocusDashboardWorkload }>(
    '/focus/dashboard/workload',
    { params },
  );
  return res.data ?? { teachers: [] };
}
