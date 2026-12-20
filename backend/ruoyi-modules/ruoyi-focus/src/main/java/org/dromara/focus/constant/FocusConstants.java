package org.dromara.focus.constant;

/**
 * 专注力业务模块通用常量（对应 SDD v1.0 第 3 章全局约定）
 *
 * @author aiep-focus
 */
public interface FocusConstants {

    /** 平台母版租户 */
    String MASTER_TENANT = "000000";

    /** 业务数据来源：1 真实采集 2 人工录入 3 演示模拟 */
    String DATA_SOURCE_REAL = "1";
    String DATA_SOURCE_MANUAL = "2";
    String DATA_SOURCE_DEMO = "3";

    /** 逻辑删除标记 */
    String DEL_FLAG_NORMAL = "0";
    String DEL_FLAG_DELETED = "1";

    /** 同意范围位（scope bits） */
    int CONSENT_SCOPE_ASSESS = 1;
    int CONSENT_SCOPE_TRAIN = 1 << 1;
    int CONSENT_SCOPE_AI = 1 << 2;
    int CONSENT_SCOPE_SHARE = 1 << 3;

    /** 业务编号前缀（BizNoGenerator） */
    String PREFIX_CHILD = "C";
    String PREFIX_ASSESSMENT = "AS";
    /** 个别化计划（IEP / IRP / 送教上门 SJ） */
    String PREFIX_PLAN_IEP = "IEP";
    String PREFIX_PLAN_IRP = "IRP";
    String PREFIX_PLAN_SJ = "SJ";
    String PREFIX_GOAL_MEETING = "MT";
    String PREFIX_STAGE_REVIEW = "SM";
    String PREFIX_CONSENT = "CT";
    String PREFIX_GRANT = "GR";
    String PREFIX_REFERRAL = "RF";
    String PREFIX_REPORT = "RP";
    String PREFIX_RESCUE = "RS";
    String PREFIX_SETTLEMENT = "ST";

    /** 租户套餐：3001 特教学校版 3002 康复医院版 3003 定点康复机构版 3004 全功能试点版 */
    long PACKAGE_SCHOOL = 3001L;
    long PACKAGE_HOSPITAL = 3002L;
    long PACKAGE_AGENCY = 3003L;
    long PACKAGE_PILOT_FULL = 3004L;
}
