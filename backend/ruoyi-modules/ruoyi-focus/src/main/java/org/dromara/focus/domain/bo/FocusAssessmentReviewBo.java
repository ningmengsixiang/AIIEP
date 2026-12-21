package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 评估复核入参（POST /focus/assessment/{id}/review，F3.6 / AC-27）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentReviewBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过（true 通过并完成；false 退回修改） */
    @NotNull(message = "复核结果不能为空")
    private Boolean pass;

    /** 复核意见（退回时必填） */
    @Size(max = 500, message = "复核意见不能超过 500 字")
    private String comment;
}
