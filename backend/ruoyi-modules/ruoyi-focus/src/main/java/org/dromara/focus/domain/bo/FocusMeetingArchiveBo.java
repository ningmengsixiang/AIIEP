package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 团队会议归档入参（POST /focus/meeting/{id}/archive，F4.5）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingArchiveBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会议纪要（归档必填） */
    @NotBlank(message = "会议纪要不能为空")
    @Size(max = 20000, message = "会议纪要不能超过 20000 字")
    private String minutes;

    /** 会议决议（归档必填） */
    @NotBlank(message = "会议决议不能为空")
    @Size(max = 1000, message = "会议决议不能超过 1000 字")
    private String decision;
}