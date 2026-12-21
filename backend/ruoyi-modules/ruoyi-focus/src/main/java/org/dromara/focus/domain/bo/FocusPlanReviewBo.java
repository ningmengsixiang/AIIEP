package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 计划审核入参（POST /focus/plan/{id}/review，F4.6）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanReviewBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过（true 通过进入待签字；false 退回草稿） */
    @NotNull(message = "审核结果不能为空")
    private Boolean pass;

    /** 审核意见（退回时必填） */
    @Size(max = 500, message = "审核意见不能超过 500 字")
    private String comment;
}