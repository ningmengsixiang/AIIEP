package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评估详情视图对象（含 9 维度任务配置、明细、得分与复核信息，F3.4 / F3.5 / F3.6）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FocusAssessmentDetailVo extends FocusAssessmentVo {

    private static final long serialVersionUID = 1L;

    /** 儿童性别 / 出生日期等详情补充（脱敏前基础字段） */
    private String childGender;
    private String childBirthDate;

    /** 阈值版本规则 JSON */
    private String thresholdRulesJson;
    /** 是否已校准（0未校准 1已校准） */
    private String thresholdCalibrated;
    /** 表现分布标签（未校准也仅展示分布，不给分级结论） */
    private String distributionLabel;
    /** 分级标签（仅阈值已校准且评估已完成复核时输出，否则为空） */
    private String gradeLabel;

    private String strengths;
    private String concerns;
    private String observationNote;

    /** 维度得分（{dimCode:score}，提交后生成） */
    private Map<String, BigDecimal> dimScores = new LinkedHashMap<>();

    /** 9 维度配置、任务与已录入明细 */
    private List<FocusAssessmentDimensionVo> dimensions = new ArrayList<>();
}
