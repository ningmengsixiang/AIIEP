package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 机构看板 VO（F11.1 / T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusDashboardOrgVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String orgName;
    private String weekStart;
    private String weekEnd;
    private Date generatedAt;
    private Integer childCount;
    private Integer weekTrainingCount;
    private BigDecimal attendanceRate;
    private BigDecimal assessmentCompletionRate;
    private BigDecimal iepCoverageRate;
    private BigDecimal goalAchievementRate;
    private Integer reportSignedCount;
    private Integer rescueActiveCount;
    private Integer monthServiceCount;
    private Integer settlementPendingCount;
    private List<WeeklyPoint> weeklyTrend = new ArrayList<>();

    @Data
    public static class WeeklyPoint implements Serializable {
        private static final long serialVersionUID = 1L;
        private String weekStart;
        private String weekEnd;
        private Integer sessionCount;
        private BigDecimal attendanceRate;
    }
}