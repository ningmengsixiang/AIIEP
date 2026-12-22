package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 训练场次维度时长占比项（GET /focus/session/summary，T18）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionDimensionShareVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dimensionCode;
    private String dimensionName;
    /** 完成场次数 */
    private Integer sessionCount;
    /** 完成时长（秒） */
    private Long durationSec;
    /** 完成时长（分钟，向下取整） */
    private Long durationMinutes;
    /** 占总完成时长比例（0–1，四位小数） */
    private BigDecimal ratio;
}