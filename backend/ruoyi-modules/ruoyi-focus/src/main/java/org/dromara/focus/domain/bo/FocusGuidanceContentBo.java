package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 居家干预指导库新增 / 编辑入参（T33） */
@Data
public class FocusGuidanceContentBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过200字")
    private String title;

    @NotBlank(message = "维度不能为空")
    private String dimension;

    private Integer ageMin;

    private Integer ageMax;

    /** 场景标签（家庭 / 外出） */
    private List<String> sceneTags;

    /** 1 图文 / 2 短视频 */
    @NotBlank(message = "内容类型不能为空")
    private String contentType;

    /** 媒体文件 ID（图片 / 视频，最多 6 个） */
    private List<String> mediaIds;

    @Size(max = 5000, message = "正文不能超过5000字")
    private String body;

    /** 是否 AI 生成（0否 1是，默认 0） */
    private String isAiGenerated;
}
