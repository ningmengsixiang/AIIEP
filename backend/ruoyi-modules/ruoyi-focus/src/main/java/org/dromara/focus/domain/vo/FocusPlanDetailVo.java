package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 计划详情视图对象（目标、服务、会议、签字、评量、版本链、评估依据）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FocusPlanDetailVo extends FocusPlanVo {

    private static final long serialVersionUID = 1L;

    private String childGender;
    private LocalDate childBirthDate;

    /** 引用评估依据（F4.3：维度得分、优势 / 关注项） */
    private LocalDate sourceAssessmentDate;
    private String sourceAssessmentType;
    private BigDecimal sourceAssessmentTotalScore;
    private Map<String, BigDecimal> sourceDimScores = new LinkedHashMap<>();
    private String sourceStrengths;
    private String sourceConcerns;

    /** 签字记录（解析后的 JSON：guardianSign / orgSign） */
    private Map<String, Object> signRecord = new LinkedHashMap<>();

    private List<FocusPlanGoalVo> goals = new ArrayList<>();
    private List<FocusPlanServiceVo> services = new ArrayList<>();
    private List<FocusPlanVersionVo> versions = new ArrayList<>();
    private List<FocusPlanMeetingVo> meetings = new ArrayList<>();
    private List<FocusPlanReviewVo> reviews = new ArrayList<>();
}