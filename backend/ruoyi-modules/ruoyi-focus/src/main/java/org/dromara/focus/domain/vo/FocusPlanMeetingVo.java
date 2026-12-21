package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 计划详情内的团队会议摘要（会议完整维护属 T15）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanMeetingVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String meetingNo;
    private Long planId;
    private Integer planVersion;
    private Date meetingTime;
    private String place;
    private String hostName;
    private String guardianAttended;
    private String decision;
    private String status;
    private Date createTime;
}