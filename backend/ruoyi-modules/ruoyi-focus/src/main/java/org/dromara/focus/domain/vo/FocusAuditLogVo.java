package org.dromara.focus.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.focus.domain.FocusAuditLog;

import java.io.Serializable;
import java.util.Date;

/**
 * 审计日志视图对象（F1.5 / SDD T04）
 *
 * @author aiep-focus
 */
@Data
@AutoMapper(target = FocusAuditLog.class)
public class FocusAuditLogVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantId;
    private Long userId;
    private String userName;
    private String roleName;
    private String module;
    private String action;
    private String objType;
    private String objId;
    private String objName;
    private String beforeJson;
    private String afterJson;
    private String ip;
    private String result;
    private String errorMsg;
    private Date opTime;
}