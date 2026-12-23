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

    /**
     * 同意范围位（scope bits，与字典 focus_consent_scope 对齐）：
     * 1 评估与训练数据 / 2 影像与眼动数据 / 4 向转介机构共享 /
     * 8 筛查视频 / 16 辅助检查数据 / 32 数字疗法与AI对话 / 64 家庭任务与打卡 /
     * 128 课堂观察与融合教育 / 256 跨机构共享升级 / 512 远程督导
     */
    int CONSENT_SCOPE_ASSESS_TRAIN = 1;
    int CONSENT_SCOPE_EYE = 2;
    int CONSENT_SCOPE_SHARE = 4;
    int CONSENT_SCOPE_SCREEN_VIDEO = 8;
    int CONSENT_SCOPE_ASSIST_EXAM = 16;
    int CONSENT_SCOPE_DTX_AI = 32;
    int CONSENT_SCOPE_HOME_TASK = 64;
    int CONSENT_SCOPE_CLASSROOM = 128;
    int CONSENT_SCOPE_SHARE_UPGRADE = 256;
    int CONSENT_SCOPE_SUPERVISION = 512;
    int CONSENT_SCOPE_ALL = CONSENT_SCOPE_ASSESS_TRAIN | CONSENT_SCOPE_EYE | CONSENT_SCOPE_SHARE
        | CONSENT_SCOPE_SCREEN_VIDEO | CONSENT_SCOPE_ASSIST_EXAM | CONSENT_SCOPE_DTX_AI
        | CONSENT_SCOPE_HOME_TASK | CONSENT_SCOPE_CLASSROOM | CONSENT_SCOPE_SHARE_UPGRADE
        | CONSENT_SCOPE_SUPERVISION;

    /** 同意记录状态（focus_consent_record.status：1 有效 2 已撤回 3 已过期 4 已变更） */
    String CONSENT_RECORD_VALID = "1";
    String CONSENT_RECORD_WITHDRAWN = "2";
    String CONSENT_RECORD_EXPIRED = "3";
    String CONSENT_RECORD_CHANGED = "4";

    /** 儿童同意状态（focus_child.consent_status：0 无 1 有效 2 已过期 3 已撤回） */
    String CONSENT_STATUS_NONE = "0";
    String CONSENT_STATUS_VALID = "1";
    String CONSENT_STATUS_EXPIRED = "2";
    String CONSENT_STATUS_WITHDRAWN = "3";

    /** 同意书到期提醒天数参数键（默认 30 天） */
    String CONFIG_CONSENT_REMIND_DAYS = "focus.consent.remind.days";
    int DEFAULT_CONSENT_REMIND_DAYS = 30;

    /** 工作台期限提醒参数键与默认值（SDD 系统参数表） */
    String CONFIG_PLAN_DUE_REMIND_DAYS = "focus.plan.due.remind.days";
    int DEFAULT_PLAN_DUE_REMIND_DAYS = 14;
    String CONFIG_GOAL_DUE_REMIND_DAYS = "focus.goal.due.remind.days";
    int DEFAULT_GOAL_DUE_REMIND_DAYS = 7;
    String CONFIG_AGREEMENT_REMIND_DAYS = "focus.agreement.remind.days";
    int DEFAULT_AGREEMENT_REMIND_DAYS = 30;
    String CONFIG_GRANT_REMIND_DAYS = "focus.grant.remind.days";
    int DEFAULT_GRANT_REMIND_DAYS = 30;

    /** 评估自审开关参数（默认允许：true 允许评估人复核自己的评估；false 须不同人） */
    String CONFIG_REVIEW_SELF_ALLOW = "focus.review.self.allow";

    /** 评估报告导出水印模板（默认机构名 / 操作人 / 日期，最终补齐 AI-IEP 标识） */
    String CONFIG_REPORT_WATERMARK = "focus.report.watermark";
    String DEFAULT_REPORT_WATERMARK = "{orgName} | {operator} | {date} | AI-IEP";

    /** 评估报告固定合规声明（F3.1 / F3.7） */
    String ASSESS_DISCLAIMER = "本评估为能力表现观察，不作为医学诊断依据";

    /** 评估状态（focus_assessment.status：0 待开始 1 进行中 2 待复核 3 已完成 4 已作废） */
    String ASSESS_STATUS_PENDING = "0";
    String ASSESS_STATUS_IN_PROGRESS = "1";
    String ASSESS_STATUS_REVIEW = "2";
    String ASSESS_STATUS_DONE = "3";
    String ASSESS_STATUS_VOID = "4";

    /** 计划类型（focus_iep_plan.plan_type：1 IEP 教育 2 IRP 康复 3 送教上门教育康复方案） */
    String PLAN_TYPE_IEP = "1";
    String PLAN_TYPE_IRP = "2";
    String PLAN_TYPE_SJ = "3";

    /** 计划状态（focus_iep_plan.status：0 草稿 1 待审议 2 待签字 3 已生效 4 执行中 5 待复评 6 已结案 7 已修订） */
    String PLAN_STATUS_DRAFT = "0";
    String PLAN_STATUS_REVIEW = "1";
    String PLAN_STATUS_SIGN = "2";
    String PLAN_STATUS_EFFECTIVE = "3";
    String PLAN_STATUS_EXECUTING = "4";
    String PLAN_STATUS_STAGE_REVIEW = "5";
    String PLAN_STATUS_CLOSED = "6";
    String PLAN_STATUS_REVISED = "7";

    /** 目标类型（1 长期 2 短期） */
    String GOAL_TYPE_LONG = "1";
    String GOAL_TYPE_SHORT = "2";

    /** 目标状态（1 未开始 2 进行中 3 已达成 4 未达成 5 已调整 6 已取消） */
    String GOAL_STATUS_NOT_STARTED = "1";
    String GOAL_STATUS_IN_PROGRESS = "2";
    String GOAL_STATUS_ACHIEVED = "3";
    String GOAL_STATUS_NOT_ACHIEVED = "4";
    String GOAL_STATUS_ADJUSTED = "5";
    String GOAL_STATUS_CANCELLED = "6";

    /** 团队会议状态（focus_team_meeting.status：1 待补充纪要 2 已归档） */
    String MEETING_STATUS_PENDING = "1";
    String MEETING_STATUS_ARCHIVED = "2";

    /** 阶段评量状态（focus_stage_review.status：0 待评 1 待复核 2 已确认 3 已作废） */
    String REVIEW_STATUS_PENDING = "0";
    String REVIEW_STATUS_REVIEWING = "1";
    String REVIEW_STATUS_CONFIRMED = "2";
    String REVIEW_STATUS_VOID = "3";

    /** 阶段评量达成程度（focus_stage_review_item.achieve_level：1 达成 2 部分达成 3 未达成 4 不再适用） */
    String ACHIEVE_LEVEL_ACHIEVED = "1";
    String ACHIEVE_LEVEL_PARTIAL = "2";
    String ACHIEVE_LEVEL_NOT_ACHIEVED = "3";
    String ACHIEVE_LEVEL_NOT_APPLICABLE = "4";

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

    /** 2.0 全域儿童主索引编号（GL-YYYY-######，平台级 000000，按年重置） */
    String PREFIX_GLOBAL_INDEX = "GL";

    /** 2.0 主索引状态（focus_child_global_index.status：1 正常 2 已合并 3 已停用） */
    String GLOBAL_INDEX_STATUS_NORMAL = "1";
    String GLOBAL_INDEX_STATUS_MERGED = "2";
    String GLOBAL_INDEX_STATUS_DISABLED = "3";

    /** 2.0 主索引挂接状态（focus_child_index_link.link_status：1 有效 2 已拆分 3 已回滚） */
    String GLOBAL_INDEX_LINK_ACTIVE = "1";
    String GLOBAL_INDEX_LINK_SPLIT = "2";
    String GLOBAL_INDEX_LINK_ROLLED_BACK = "3";

    /** 2.0 主索引辅助匹配键开关 */
    String CONFIG_GLOBAL_INDEX_ASSIST_KEYS = "focus.global-index.assist-keys.enabled";

    /** 租户套餐：3001 特教学校版 3002 康复医院版 3003 定点康复机构版 3004 全功能试点版 */
    long PACKAGE_SCHOOL = 3001L;
    long PACKAGE_HOSPITAL = 3002L;
    long PACKAGE_AGENCY = 3003L;
    long PACKAGE_PILOT_FULL = 3004L;

    /** 2.0 融合教育（普通学校） */
    long PACKAGE_INCLUSIVE_SCHOOL = 3005L;

    /** 跨机构只读授权范围位（与字典 focus_grant_scope 对齐：1 档案摘要 / 2 评估 / 4 计划 / 8 报告） */
    int GRANT_SCOPE_SUMMARY = 1;
    int GRANT_SCOPE_ASSESSMENT = 2;
    int GRANT_SCOPE_PLAN = 4;
    int GRANT_SCOPE_REPORT = 8;
    int GRANT_SCOPE_ALL = GRANT_SCOPE_SUMMARY | GRANT_SCOPE_ASSESSMENT | GRANT_SCOPE_PLAN | GRANT_SCOPE_REPORT;

    /** 授权状态（focus_data_grant.status：1 有效 2 已撤销 3 已过期） */
    String GRANT_STATUS_VALID = "1";
    String GRANT_STATUS_REVOKED = "2";
    String GRANT_STATUS_EXPIRED = "3";

    /** 转介方向（focus_referral.direction：1 转入 2 转出） */
    String REFERRAL_DIRECTION_IN = "1";
    String REFERRAL_DIRECTION_OUT = "2";

    /** 转介状态（focus_referral.status：1 已登记 2 已完成 3 已取消） */
    String REFERRAL_STATUS_REGISTERED = "1";
    String REFERRAL_STATUS_COMPLETED = "2";
    String REFERRAL_STATUS_CANCELLED = "3";

    /** 关卡库状态（focus_level.status：1 上架 0 下架） */
    String LEVEL_STATUS_ON = "1";
    String LEVEL_STATUS_OFF = "0";

    /** 训练计划项状态（focus_training_plan.status：1 生效 2 停用 3 已作废） */
    String TRAINING_PLAN_STATUS_ACTIVE = "1";
    String TRAINING_PLAN_STATUS_DISABLED = "2";
    String TRAINING_PLAN_STATUS_VOID = "3";

    /** 训练计划项执行状态（focus_training_plan.exec_status：0 未开始 1 进行中 2 已完成） */
    String EXEC_STATUS_NOT_STARTED = "0";
    String EXEC_STATUS_IN_PROGRESS = "1";
    String EXEC_STATUS_COMPLETED = "2";

    /** 目标变更待确认标记（focus_training_plan.change_flag：0 否 1 是） */
    String CHANGE_FLAG_NO = "0";
    String CHANGE_FLAG_YES = "1";

    /** 排课考勤（focus_schedule.attendance：0 未到 1 到场 2 迟到 3 请假 4 缺勤） */
    String ATTENDANCE_NOT_YET = "0";
    String ATTENDANCE_PRESENT = "1";
    String ATTENDANCE_LATE = "2";
    String ATTENDANCE_LEAVE = "3";
    String ATTENDANCE_ABSENT = "4";

    /** 训练计划项编号前缀（TP-yymm-0001） */
    String PREFIX_TRAINING_ITEM = "TP";

    /** 训练场次状态（focus_training_session.status：0 进行中 1 完成 2 中止） */
    String SESSION_STATUS_IN_PROGRESS = "0";
    String SESSION_STATUS_FINISHED = "1";
    String SESSION_STATUS_ABORTED = "2";

    /** 训练场次来源（focus_training_session.source：1 设备采集 2 治疗师旁记） */
    String SESSION_SOURCE_DEVICE = "1";
    String SESSION_SOURCE_MANUAL = "2";

    /** 离线补传标记（focus_training_session.offline_flag：0 否 1 是） */
    String OFFLINE_FLAG_NO = "0";
    String OFFLINE_FLAG_YES = "1";

    /** 单次训练时长守护参数（SDD 系统参数：默认 15 分钟，机构可配，硬上限 30 分钟） */
    String CONFIG_TRAINING_MAX_MINUTES = "focus.training.max.minutes";
    String CONFIG_TRAINING_MAX_LIMIT = "focus.training.max.limit";
    int DEFAULT_TRAINING_MAX_MINUTES = 15;
    int DEFAULT_TRAINING_MAX_LIMIT = 30;

    /** 观察记录场景（focus_observation.scene：1 课堂 2 训练 3 家庭） */
    String OBS_SCENE_CLASS = "1";
    String OBS_SCENE_TRAIN = "2";
    String OBS_SCENE_FAMILY = "3";

    /** 观察记录来源（focus_observation.data_source：1 设备 2 专业观察，3 演示模拟沿用全局 data_source 约定） */
    String OBS_DATA_SOURCE_DEVICE = "1";
    String OBS_DATA_SOURCE_PRO = "2";

    /** 观察记录本人可编辑窗口（小时，DDD ObservationRecord.update：仅本人且 24 小时内） */
    int OBS_EDIT_WINDOW_HOURS = 24;

    /** 周月聚合周期类型（T20 F7.3） */
    String PERIOD_TYPE_WEEK = "week";
    String PERIOD_TYPE_MONTH = "month";

    /** 报告类型（focus_report.report_type：1 阶段 2 结案 3 评估 4 家长版） */
    String REPORT_TYPE_STAGE = "1";
    String REPORT_TYPE_CLOSURE = "2";
    String REPORT_TYPE_ASSESSMENT = "3";
    String REPORT_TYPE_PARENT = "4";

    /** 报告状态（focus_report.status：0 草稿 1 待审核 2 已签发 3 已作废） */
    String REPORT_STATUS_DRAFT = "0";
    String REPORT_STATUS_PENDING = "1";
    String REPORT_STATUS_SIGNED = "2";
    String REPORT_STATUS_INVALID = "3";

    /** 报告固定合规声明 */
    String REPORT_DISCLAIMER = ASSESS_DISCLAIMER;

    /** 救助状态（focus_rescue_record.status：0 待申请 1 审核中 2 已备案 3 服务中 4 待结算 5 已结算 6 已到期 7 已作废） */
    String RESCUE_STATUS_PENDING = "0";
    String RESCUE_STATUS_AUDITING = "1";
    String RESCUE_STATUS_FILED = "2";
    String RESCUE_STATUS_SERVING = "3";
    String RESCUE_STATUS_SETTLING = "4";
    String RESCUE_STATUS_SETTLED = "5";
    String RESCUE_STATUS_EXPIRED = "6";
    String RESCUE_STATUS_VOID = "7";

    /** 救助类型（1 0-6 集中 2 7+ 机构+社区+家庭 3 7+ 集中 4 视力） */
    String RESCUE_TYPE_0_6_CENTER = "1";
    String RESCUE_TYPE_7_PLUS_COMMUNITY = "2";
    String RESCUE_TYPE_7_PLUS_CENTER = "3";
    String RESCUE_TYPE_VISION = "4";

    /** 救助到期提醒天数配置（默认 90 天） */
    String CONFIG_RESCUE_REMIND_DAYS = "focus.rescue.remind.days";
    int DEFAULT_RESCUE_REMIND_DAYS = 90;

    /** 月度结算默认救助标准金额（未配置时取 0） */
    String CONFIG_RESCUE_MONTHLY_AMOUNT = "focus.rescue.monthly.amount";

    /** AI 辅助总开关（false / true） */
    String CONFIG_AI_ENABLED = "focus.ai.enabled";
    String AI_SCENE_PLAN = "1";
    String AI_SCENE_REPORT = "2";
    String AI_SCENE_QA = "3";
    String AI_MODEL_VERSION = "local-rule-2026.12";
    String AI_KB_VERSION = "policy-kb-2025.1";
    String AI_NOTICE = "AI 生成，仅供专业人员参考，须经人工核对确认后使用，不会自动保存为正式目标";
    String AI_QA_NOTICE = "AI 基于内置政策知识库检索生成，仅供参考，请以最新政策和主管部门解释为准";

    /** 2.0 转介闭环编号前缀（RL-yymm-0001） */
    String PREFIX_REFERRAL_LOOP = "RL";
    /** 2.0 共享授权编号前缀（SG-yymm-0001，平台级） */
    String PREFIX_SHARE_GRANT = "SG";
    /** 2.0 评估复用编号前缀（ER-yymm-0001，平台级） */
    String PREFIX_EVAL_REF = "ER";

    /** 家庭训练任务（HT-YYMM-0001） */
    String PREFIX_HOME_TASK = "HT";
    /** 2.0 筛查编号前缀（SCR-yyyymmdd-0001） */
    String PREFIX_SCREEN = "SCR";
    /** 2.0 筛查线索编号前缀（SL-yymm-0001） */
    String PREFIX_SCREEN_LEAD = "SL";
    /** 2.0 数字疗法处方编号前缀（RX-yymm-0001） */
    String PREFIX_DTX_RX = "RX";
    /** 2.0 辅助检查编号前缀（AE-yymm-0001） */
    String PREFIX_ASSIST_EXAM = "AE";
    /** 2.0 课堂快评编号前缀（CO-yymm-0001） */
    String PREFIX_CLASSROOM_OBS = "CO";
    String PREFIX_STRATEGY_CARD = "SC";
    String PREFIX_STRATEGY_TPL = "SP";
    String PREFIX_TOOLKIT = "KT";
    String PREFIX_ITINERANT = "IT";

    /** 转介闭环状态（0草稿 1待家长确认 2待接收 3已接案 4服务中 5已完成 6已关闭） */
    String REF_LOOP_DRAFT = "0";
    String REF_LOOP_WAIT_PARENT = "1";
    String REF_LOOP_WAIT_RECEIVE = "2";
    String REF_LOOP_ACCEPTED = "3";
    String REF_LOOP_SERVING = "4";
    String REF_LOOP_COMPLETED = "5";
    String REF_LOOP_CLOSED = "6";

    /** 转介关闭类型（1家长拒绝 2接收拒绝 3超时过期 4发起方撤回 5其他） */
    String REF_CLOSE_PARENT = "1";
    String REF_CLOSE_RECEIVER = "2";
    String REF_CLOSE_EXPIRE = "3";
    String REF_CLOSE_WITHDRAW = "4";
    String REF_CLOSE_OTHER = "5";

    /** 转介来源（1筛查转介 2机构转介 3手动） */
    String REF_SOURCE_SCREEN = "1";
    String REF_SOURCE_ORG = "2";
    String REF_SOURCE_MANUAL = "3";

    /** 共享范围（1仅报告摘要 2报告全文 3评估 4计划） */
    String SHARE_SCOPE_SUMMARY = "1";
    String SHARE_SCOPE_REPORT = "2";
    String SHARE_SCOPE_ASSESSMENT = "3";
    String SHARE_SCOPE_PLAN = "4";

    /** 转介过期天数配置（默认 7 天）与提醒提前小时数 */
    String CONFIG_REFERRAL_EXPIRE_DAYS = "focus.referral.expire.days";
    int DEFAULT_REFERRAL_EXPIRE_DAYS = 7;
    int REFERRAL_REMIND_HOURS = 24;
}
