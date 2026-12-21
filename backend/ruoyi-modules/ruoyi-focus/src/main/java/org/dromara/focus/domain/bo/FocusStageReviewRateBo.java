package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 阶段评量逐条打分入参（PUT /focus/stage-review/{id}/item，F4.8 / R09）
 *
 * <p>achieve_level 无默认值，必须由人工显式选择；评量项只来自快照，不可增删。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewRateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评量项目标ID（必须属于该评量快照） */
    @NotNull(message = "目标ID不能为空")
    private Long goalId;

    /** 达成程度（1达成 2部分达成 3未达成 4不再适用） */
    @NotBlank(message = "请选择达成程度")
    @Pattern(regexp = "^[1-4]$", message = "达成程度只能为 1 达成 / 2 部分达成 / 3 未达成 / 4 不再适用")
    private String achieveLevel;

    /** 评量依据 */
    @NotBlank(message = "评量依据不能为空")
    @Size(max = 500, message = "评量依据不能超过 500 字")
    private String basis;

    /** 调整建议 */
    @Size(max = 500, message = "调整建议不能超过 500 字")
    private String suggestion;
}