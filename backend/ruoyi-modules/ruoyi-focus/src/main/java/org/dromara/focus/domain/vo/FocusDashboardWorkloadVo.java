package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 教师工作量 VO（F11.2 / T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusDashboardWorkloadVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String from;
    private String to;
    private Date generatedAt;
    private Integer teacherCount;
    private Integer totalSessionCount;
    private Integer totalMinutes;
    private BigDecimal avgSessionsPerTeacher;
    private BigDecimal avgMinutesPerTeacher;
    private List<TeacherWorkload> teachers = new ArrayList<>();

    @Data
    public static class TeacherWorkload implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long userId;
        private String userName;
        private String nickName;
        private String roleNames;
        private Integer childCount;
        private Integer assessmentCount;
        private Integer sessionCount;
        private Integer totalMinutes;
        private Integer reportCount;
        private BigDecimal attendanceRate;
    }
}