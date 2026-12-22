package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

/** 家庭任务点评 / 留言 VO */
@Data
public class FocusHomeTaskCommentVo {
    private Long id;
    private Long taskId;
    private Long checkinId;
    private Long authorId;
    /** therapist / parent */
    private String authorType;
    private String authorName;
    private String content;
    private Long voiceFileId;
    private Date createTime;
}
