package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 计划签字生效返回（POST /focus/plan/{id}/sign，示例 2）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanSignVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long planId;
    private Integer versionNo;
    private String status;
    private Date effectiveAt;
}