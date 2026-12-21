package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 阶段评量复核入参（POST /focus/stage-review/{id}/audit，F4.8）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewAuditBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过（true 通过并计算达成率；false 退回修改） */
    @NotNull(message = "复核结论不能为空")
    private Boolean pass;

    /** 复核意见（退回时必填） */
    @Size(max = 500, message = "复核意见不能超过 500 字")
    private String comment;
}