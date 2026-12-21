package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 计划结案入参（POST /focus/plan/{id}/close，F4.11）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanCloseBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 结案总结（必填） */
    @Size(max = 2000, message = "结案总结不能超过 2000 字")
    private String closeSummary;
}