package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 评估任务配置视图对象（F12.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessTaskVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String dimensionCode;
    private String taskCode;
    private String taskName;
    private String version;
    private String guideText;
    private String resultOptions;
    private String scoreRule;
    private BigDecimal weight;
    private String levelCode;
    private String status;
    private Integer sortOrder;
    /** 是否已被评估明细引用（被引用后不可修改原行，只能新建版本） */
    private Boolean referenced;
    private Date createTime;
    private Date updateTime;
}