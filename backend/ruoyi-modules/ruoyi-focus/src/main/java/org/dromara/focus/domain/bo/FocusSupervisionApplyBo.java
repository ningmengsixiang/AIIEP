package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 家长发起督导预约入参（POST /api/parent/tasks/{taskId}/supervision） */
@Data
public class FocusSupervisionApplyBo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 期望时段（1–3 个，如 2026-12-24 10:00-11:00） */
    @NotEmpty(message = "请至少填写 1 个期望时段")
    @Size(max = 3, message = "期望时段最多填写 3 个")
    private List<String> preferSlots;

    @NotBlank(message = "请描述想咨询的问题")
    @Size(max = 1000, message = "问题描述不能超过1000字")
    private String questionDesc;
}
