package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 计划建议结果 VO（T23 / AC-16）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiPlanSuggestVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long logId;
    private String scene = "1";
    private String sceneLabel = "计划建议";
    private Boolean aiFlag = Boolean.TRUE;
    private String notice;
    private String modelVersion;
    private String inputDigest;
    private Long childId;
    private String childName;
    private String assessmentNo;
    private String assessmentDate;
    private String assessmentSummary;
    private List<GoalSuggestion> suggestions = new ArrayList<>();
    private String disclaimer;

    @Data
    public static class GoalSuggestion implements Serializable {
        private static final long serialVersionUID = 1L;
        private String dimensionCode;
        private String dimensionName;
        private String goalDesc;
        private String baselineHint;
        private String targetHint;
        private String measureMethod;
        private String measureFreq;
        private String rationale;
    }
}