package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 审计日志（表 focus_audit_log，只写）
 *
 * @author aiep-focus
 */
@Data
@TableName("focus_audit_log")
public class FocusAuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private String tenantId;
    private Long userId;
    private String userName;
    private String roleName;
    /** 模块（child/assessment/plan...） */
    private String module;
    /** 动作（view_field/add/edit/invalidate/review/sign/revise/export/grant/read_cross/audit_query/tenant_init...） */
    private String action;
    private String objType;
    private String objId;
    private String objName;
    private String beforeJson;
    private String afterJson;
    private String ip;
    /** 结果（1成功 0失败） */
    private String result;
    private String errorMsg;
    /** 操作原因（合并 / 拆分 / 回滚 / 作废等强制原因动作） */
    private String reason;
    private Date opTime;
    private Long createDept;
    private Long createBy;
    private Date createTime;
}
