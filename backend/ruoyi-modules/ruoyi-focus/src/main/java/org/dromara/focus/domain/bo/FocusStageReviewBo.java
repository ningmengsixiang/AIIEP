package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 阶段评量列表查询条件（GET /focus/stage-review/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评量编号 */
    private String reviewNo;

    /** 计划ID */
    private Long planId;

    /** 儿童ID */
    private Long childId;

    /** 儿童姓名（模糊） */
    private String childName;

    /** 状态（0待评 1待复核 2已确认 3已作废） */
    private String status;

    /** 计划版本 */
    private Integer planVersion;
}