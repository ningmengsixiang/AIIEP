package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 评估详情中的维度卡片（9 维度任务配置 + 已录入明细 + 维度得分）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentDimensionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dimensionCode;
    private String dimensionName;
    private String description;
    private Integer sortOrder;
    /** 已提交后该维度得分（未提交为空） */
    private BigDecimal score;
    private List<FocusAssessTaskVo> tasks = new ArrayList<>();
    private List<FocusAssessmentItemVo> items = new ArrayList<>();
}
