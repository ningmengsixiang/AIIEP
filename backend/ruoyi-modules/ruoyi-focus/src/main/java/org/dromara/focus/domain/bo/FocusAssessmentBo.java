package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 评估列表查询条件（GET /focus/assessment/list，F3.2）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String assessmentNo;
    private Long childId;
    private String childName;
    private String assessType;
    private String status;
}
