package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 目标库视图对象（F4.4 / F12.3）
 *
 * @author aiep-focus
 */
@Data
public class FocusGoalLibraryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String dimensionCode;
    private String dimensionName;
    private String ageRange;
    private String difficulty;
    private String goalDesc;
    private String baselineHint;
    private String targetHint;
    private String measureMethod;
    private String measureFreq;
    private String status;
    private Integer sortOrder;
    private Date createTime;
    private Date updateTime;
}