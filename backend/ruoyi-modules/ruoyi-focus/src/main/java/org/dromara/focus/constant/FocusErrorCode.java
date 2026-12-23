package org.dromara.focus.constant;

import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

/**
 * 业务错误码（模块码 4 开头，对应 SDD v1.0 第 4.2 节错误码表）
 *
 * @author aiep-focus
 */
@Getter
public enum FocusErrorCode {

    MEMBER_KEEP_PRIMARY(40011, "必须保留至少一名主责教师或治疗师"),
    GOAL_QUANTIFY_MISSING(40021, "短期目标量化字段缺失：{}"),
    TEXT_FORBIDDEN_WORD(40022, "文本包含禁用词：{}"),
    DEMO_DATA_FORBIDDEN(40030, "生产环境不允许写入模拟数据"),
    CONSENT_REQUIRED(40301, "该儿童尚无有效知情同意，请先完成签署"),
    CONSENT_SCOPE_MISSING(40302, "监护人未勾选该项同意，无法使用该功能"),
    CHILD_SCOPE_DENIED(40303, "无权访问该儿童数据"),
    DATA_GRANT_INVALID(40304, "跨机构授权无效或已过期"),
    PARENT_ACCOUNT_INVALID(40305, "家长账号已注销，或与当前儿童绑定已解除"),
    PARENT_NOT_PRIMARY(40306, "非主监护人，无权执行签字、授权、续期或注销"),
    ASSESS_IN_PROGRESS(40901, "该儿童存在进行中或待复核的同类型评估"),
    ASSESS_NOT_REVIEWED(40902, "引用的评估尚未完成复核"),
    PLAN_RUNNING_EXISTS(40903, "该儿童已存在执行中的同类型计划"),
    STATE_NOT_ALLOWED(40904, "当前状态不允许该操作"),
    REVIEW_EXISTS_FOR_VERSION(40905, "该计划版本已存在有效阶段评量"),
    GOAL_NOT_IN_RUNNING_PLAN(40906, "目标不属于当前执行中的计划版本"),
    REPORT_DATA_INCOMPLETE(40907, "报告生成数据不齐备：{}"),
    TIME_RANGE_INVALID(40908, "时间范围不合法（{}）"),
    SESSION_DATA_INVALID(40909, "场次数据不合法（{}）"),
    HOME_TASK_ISSUE_INVALID(40921, "家庭任务仅可由治疗师 / 医师基于已生效短期目标下发"),
    SCREEN_VIDEO_GONE(40910, "筛查视频已删除或已过期，无法重试分析"),
    SCREEN_PRECHECK_FAIL(40911, "筛查视频预检不通过：{}"),
    SCREEN_STATE_NOT_ALLOWED(40912, "筛查记录状态不允许该操作"),
    LEAD_STATE_NOT_ALLOWED(40913, "线索状态不允许该迁移，或缺少跟进记录 / 关闭原因"),
    GLOBAL_INDEX_MATCH_INCOMPLETE(40931, "主索引匹配键不完整"),
    GLOBAL_INDEX_MERGED(40932, "主索引已合并或回滚快照不存在"),
    TENANT_PROVISION_FAILED(41001, "租户初始化失败：{}"),
    TEACHER_TENANT_DENIED(40310, "教师账号不属于当前学校租户或未授权融合教育角色"),
    ASSIST_QUALITY_UNRESOLVED(40915, "辅助检查质控问题未处置，不能提交解读"),
    ASSIST_NOT_CONFIRMED(40916, "辅助检查尚未完成医师确认，不能进入报告摘要"),
    MODEL_VERSION_REFERENCED(40934, "筛查模型版本已被业务记录引用，不能删除或修改阈值");

    private final int code;
    private final String message;

    FocusErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 构造带错误码的业务异常（框架 ServiceException 即 SDD 所称 BizException） */
    public ServiceException exception(Object... args) {
        String msg = this.message;
        if (args != null && args.length > 0) {
            for (Object arg : args) {
                msg = msg.replaceFirst("\\{\\}", java.util.regex.Matcher.quoteReplacement(String.valueOf(arg)));
            }
        }
        return new ServiceException(msg, this.code);
    }
}
