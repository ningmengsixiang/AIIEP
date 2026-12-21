package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 排课与考勤视图（周视图条目）
 *
 * @author aiep-focus
 */
@Data
public class FocusScheduleVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long childId;
    private String childNo;
    private String childName;
    private Long deptId;
    private Long planItemId;
    private String planItemNo;
    private LocalDate planDate;
    private String startTime;
    private String endTime;
    private Long implementerId;
    private String implementerName;
    private String place;
    private String attendance;
    private Date checkTime;
    private String sessionId;
    private String remark;
    private Long levelId;
    private String levelName;
    private String goalDesc;
    private String activityDesc;
    private Date createTime;
    private Date updateTime;
}
