package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 复评对比汇总（F3.8）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentCompareSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer dimensionCount;
    private Integer improvedCount;
    private Integer flatCount;
    private Integer declinedCount;
    private Integer notEvaluatedCount;
    private BigDecimal baseTotalScore;
    private BigDecimal targetTotalScore;
    private BigDecimal totalDelta;
    /** 总分变化方向：提高 / 持平 / 下降 / 未评估 */
    private String totalTrend;
}
