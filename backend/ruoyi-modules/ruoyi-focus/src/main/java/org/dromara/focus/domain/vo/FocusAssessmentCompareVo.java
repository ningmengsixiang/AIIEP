package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 复评对比视图对象（GET /focus/assessment/compare，F3.8 / V08）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentCompareVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long childId;
    private String childNo;
    /** 儿童姓名（脱敏） */
    private String childNameMask;
    private String frameworkVersion;
    private FocusAssessmentCompareSideVo base;
    private FocusAssessmentCompareSideVo target;
    private List<FocusAssessmentCompareDimensionVo> dimensions = new ArrayList<>();
    private FocusAssessmentCompareSummaryVo summary;
    /** 固定合规声明 */
    private String disclaimer;
    private Date generatedAt;
}
