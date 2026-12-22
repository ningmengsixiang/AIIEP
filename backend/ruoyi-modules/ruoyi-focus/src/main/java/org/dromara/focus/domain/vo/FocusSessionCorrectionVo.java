package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.Map;

/**
 * 训练场次更正申请留痕视图（来源 focus_audit_log module=training/action=correct，T18）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionCorrectionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审计日志ID */
    private Long auditId;
    /** 更正原因 */
    private String reason;
    /** 更正后的指标 */
    private Map<String, Object> correctedMetrics;
    /** 原场次指标（更正申请时快照） */
    private Map<String, Object> originalMetrics;
    /** 申请人ID / 姓名 */
    private Long operatorId;
    private String operatorName;
    /** 申请时间 */
    private Date opTime;
}