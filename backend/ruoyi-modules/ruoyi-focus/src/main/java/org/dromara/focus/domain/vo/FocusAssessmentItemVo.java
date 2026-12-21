package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 评估明细视图对象（F3.4）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long assessmentId;
    private String dimensionCode;
    private Long taskId;
    private String taskCode;
    private String taskName;
    private String taskVersion;
    private String itemKey;
    private String itemName;
    private String resultLevel;
    private String promptLevel;
    private Integer reactionMs;
    private Integer rounds;
    private BigDecimal score;
    private String dataSource;
    private Long recorderId;
    private String recorderName;
    private Date recordTime;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
