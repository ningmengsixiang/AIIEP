package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 计划修订入参（POST /focus/plan/{id}/revise，F4.7）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanReviseBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 修订原因（必填） */
    @Size(max = 200, message = "修订原因不能超过 200 字")
    private String reason;
}