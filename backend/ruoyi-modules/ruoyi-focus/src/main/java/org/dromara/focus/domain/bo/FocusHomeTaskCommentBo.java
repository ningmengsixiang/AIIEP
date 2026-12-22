package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 治疗师点评入参（POST /focus/family/task/{taskId}/comment） */
@Data
public class FocusHomeTaskCommentBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @Size(max = 1000, message = "点评内容不能超过1000字")
    private String content;

    /** 语音留言文件ID（可选） */
    private Long voiceFileId;

    /** 关联打卡记录ID（可选，缺省取最近一次打卡） */
    private Long checkinId;
}
