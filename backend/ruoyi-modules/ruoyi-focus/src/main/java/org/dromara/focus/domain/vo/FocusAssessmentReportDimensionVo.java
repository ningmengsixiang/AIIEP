package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 评估报告维度得分（雷达轴 / 得分表行，F3.7）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentReportDimensionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dimensionCode;
    private String dimensionName;
    private String description;
    private Integer sortOrder;
    /** 维度得分（dimScoresJson 中无该维度时为空，不补 0） */
    private BigDecimal score;
    /** 维度满分（该维度配置任务权重合计） */
    private BigDecimal maxScore;
    /** 得分率（0–100，未评估为空） */
    private BigDecimal ratio;
    /** 是否已评估（维度得分存在且非空） */
    private Boolean evaluated;
    private Integer itemCount;
    private Integer independentCount;
    private Integer promptedCount;
    private Integer failedCount;
    private Integer notEvaluatedCount;
}
