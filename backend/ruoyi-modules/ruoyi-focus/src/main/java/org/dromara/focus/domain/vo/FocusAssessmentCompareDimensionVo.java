package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 复评对比维度差值行（F3.8）。
 *
 * <p>缺失维度显式标记为「未评估」，对应分数与差值保持空，不补 0；
 * 两侧均评估时才计算差值，变化方向仅使用「提高 / 持平 / 下降」。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentCompareDimensionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dimensionCode;
    private String dimensionName;
    private Integer sortOrder;
    /** 基线（baseId）得分，未评估为空 */
    private BigDecimal baseScore;
    /** 目标（targetId）得分，未评估为空 */
    private BigDecimal targetScore;
    /** 维度满分参考（配置任务权重合计） */
    private BigDecimal maxScore;
    /** 差值 = targetScore - baseScore；任一侧未评估为空 */
    private BigDecimal delta;
    /** 变化方向：提高 / 持平 / 下降 / 未评估 */
    private String trend;
    /** 展示文本：得分或「未评估」 */
    private String baseText;
    private String targetText;
    private String deltaText;
    private Boolean baseEvaluated;
    private Boolean targetEvaluated;
}
