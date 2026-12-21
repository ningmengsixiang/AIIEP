package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 阶段评量一键带入修订入参（POST /focus/stage-review/{id}/revise，F4.8 / AC-09）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewReviseBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 修订原因（留空按评量编号自动生成） */
    @Size(max = 200, message = "修订原因不能超过 200 字")
    private String reason;
}