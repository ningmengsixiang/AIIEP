package org.dromara.focus.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 团队会议新增 / 修改入参（POST / PUT /focus/meeting，F4.5）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingSaveBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会议ID（修改时必填） */
    private Long id;

    /** 绑定计划ID（新建必填；修改不可跨计划） */
    @NotNull(message = "计划ID不能为空")
    private Long planId;

    /** 会议时间（格式 yyyy-MM-dd HH:mm:ss） */
    @NotNull(message = "会议时间不能为空")
    private Date meetingTime;

    /** 地点 */
    @Size(max = 100, message = "会议地点不能超过 100 字")
    private String place;

    /** 主持人用户ID（留空取当前登录用户） */
    private Long hostUserId;

    /** 参会人列表（至少 2 人；attended 手工勾选签到） */
    @Valid
    @NotEmpty(message = "参会人不能为空")
    @Size(min = 2, message = "参会人至少 2 人")
    private List<FocusMeetingAttendeeBo> attendees;

    /** 监护人是否参加（0否 1是，默认 0） */
    @Pattern(regexp = "^[01]$", message = "监护人是否参加只能为 0 或 1")
    private String guardianAttended;

    /** 会议纪要（可在归档时补充） */
    @Size(max = 20000, message = "会议纪要不能超过 20000 字")
    private String minutes;

    /** 会议决议 */
    @Size(max = 1000, message = "会议决议不能超过 1000 字")
    private String decision;

    /** 附件ID列表（逗号分隔） */
    @Size(max = 500, message = "附件列表不能超过 500 字")
    private String attachmentIds;
}