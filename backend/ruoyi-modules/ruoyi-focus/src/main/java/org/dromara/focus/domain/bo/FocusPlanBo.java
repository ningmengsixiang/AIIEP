package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 计划列表查询条件（GET /focus/plan/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String planNo;
    private Long childId;
    private String childName;
    private String planType;
    private String status;
    private String isCurrent;
    /** 到期提醒天数（工作台「待复评」直达：仅返回 cycle_end 在未来 N 天内且状态 3/4/5 的计划） */
    private Integer dueSoon;
}