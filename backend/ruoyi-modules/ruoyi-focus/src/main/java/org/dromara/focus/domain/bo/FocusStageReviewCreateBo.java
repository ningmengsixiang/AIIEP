package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 创建阶段评量入参（POST /focus/stage-review/create，F4.8 / AC-09）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewCreateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 计划ID（对当前版本创建评量并快照短期目标） */
    @NotNull(message = "计划ID不能为空")
    private Long planId;
}