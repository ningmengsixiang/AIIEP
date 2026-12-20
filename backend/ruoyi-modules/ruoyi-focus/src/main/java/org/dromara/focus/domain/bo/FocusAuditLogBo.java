package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 审计日志查询入参（F1.5 / SDD T04）
 *
 * @author aiep-focus
 */
@Data
public class FocusAuditLogBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模块（child/assessment/plan/org/audit...） */
    private String module;

    /** 动作（add/edit/export/audit_query...） */
    private String action;

    /** 对象类型 */
    private String objType;

    /** 对象 ID */
    private String objId;

    /** 对象名称（模糊） */
    private String objName;

    /** 操作人（模糊） */
    private String userName;

    /** 结果（1成功 0失败） */
    private String result;

    /** 操作时间起（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;

    /** 操作时间止（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}