package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 时间轴审计摘要项（审计日志 + 共享访问日志聚合，敏感字段脱敏）。
 *
 * @author aiep-focus
 */
@Data
public class FocusTimelineAuditVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    /** audit：操作审计；access：共享数据访问日志 */
    private String source;
    private String module;
    private String action;
    private String actionLabel;
    private String operatorMask;
    private String objType;
    private String objName;
    private String summary;
    private String result;
    private Date opTime;
}