package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 提交阶段评量复核入参（POST /focus/stage-review/{id}/submit）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewSubmitBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评量整体说明（可选） */
    @Size(max = 1000, message = "评量说明不能超过 1000 字")
    private String comment;
}