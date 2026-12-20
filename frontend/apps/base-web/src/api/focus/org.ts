import { requestClient } from '#/api/request';

/** 机构资料（focus_org_profile，1 租户 1 行） */
export interface FocusOrgProfile {
  /** 地址 */
  address?: string;
  /** 协议结束日期（yyyy-MM-dd） */
  agreementEnd?: string;
  /** 定点协议编号 */
  agreementNo?: string;
  /** 协议开始日期（yyyy-MM-dd） */
  agreementStart?: string;
  /** 联系人 */
  contactName?: string;
  /** 联系电话 */
  contactPhone?: string;
  id?: number | string;
  /** 初始化状态（0未初始化 1已初始化 2失败） */
  initStatus?: string;
  /** 初始化时间 */
  initTime?: string;
  /** 简介 */
  intro?: string;
  /** 负责人 */
  legalPerson?: string;
  /** 定点等级（0非定点 1一级 2二级 3三级） */
  levelCode?: string;
  /** 执业/办学许可证号 */
  licenseNo?: string;
  /** 机构名称 */
  orgName: string;
  /** 机构类型（1特教学校 2定点康复机构 3康复医院 4康复医疗中心 5其他） */
  orgType: string;
  tenantId?: string;
}

/** 查询当前租户机构资料 GET /focus/org/profile */
export async function getOrgProfileApi() {
  const res = await requestClient.get<{ data?: FocusOrgProfile }>(
    '/focus/org/profile',
  );
  return res.data;
}

/** 编辑当前租户机构资料 PUT /focus/org/profile（需 focus:org:edit） */
export async function updateOrgProfileApi(data: FocusOrgProfile) {
  return await requestClient.put<void>('/focus/org/profile', data);
}

/**
 * 定点协议到期提醒天数（系统参数 focus.agreement.remind.days，默认 30）
 * GET /system/config/configKey/{configKey}
 */
export async function getAgreementRemindDaysApi() {
  try {
    const res = await requestClient.get<{ data?: string }>(
      '/system/config/configKey/focus.agreement.remind.days',
    );
    const days = Number(res.data);
    return Number.isFinite(days) && days > 0 ? days : 30;
  } catch {
    return 30;
  }
}
