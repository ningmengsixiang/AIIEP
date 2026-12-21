package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 团队会议列表 / 详情 VO（F4.5）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String meetingNo;
    private Long planId;
    private String planNo;
    private Integer planVersion;
    private Long childId;
    private String childNo;
    private String childName;
    private Date meetingTime;
    private String place;
    private Long hostUserId;
    private String hostName;
    private List<FocusMeetingAttendeeVo> attendees;
    private String guardianAttended;
    private String minutes;
    private String decision;
    private String attachmentIds;
    private String status;
    private Date createTime;
    private Date updateTime;
}