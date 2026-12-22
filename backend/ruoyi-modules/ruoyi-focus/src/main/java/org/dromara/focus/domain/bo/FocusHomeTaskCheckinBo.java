package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 家长打卡入参（POST /api/parent/tasks/{taskId}/checkin） */
@Data
public class FocusHomeTaskCheckinBo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 完成度（1完成 2部分 3未完成） */
    @NotBlank(message = "请选择完成度")
    private String completion;

    @Size(max = 1000, message = "打卡文字不能超过1000字")
    private String contentText;

    /** 照片 / 短视频文件ID（最多 6 个，视频不超过 1 个且 ≤30 秒） */
    private List<String> mediaIds;

    /** 视频时长（秒，≤30） */
    private Integer mediaDurationSec;

    /** 是否已阅读并确认照片/视频用途单独告知（有媒体时必填 true） */
    private Boolean purposeAck;
}
