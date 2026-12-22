package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;
import java.util.List;

/** 家庭任务打卡 VO */
@Data
public class FocusHomeTaskCheckinVo {
    private Long id;
    private Long taskId;
    private Long guardianId;
    private String guardianName;
    /** 1 完成 / 2 部分完成 / 3 未完成 */
    private String completion;
    private String completionLabel;
    private String contentText;
    private List<String> mediaIds;
    private List<String> imageIds;
    private List<String> videoIds;
    private Integer mediaDurationSec;
    private Date checkinAt;
    private String isLate;
    private String lateFlag;
    private String auditRemark;
    private Date createTime;
}
