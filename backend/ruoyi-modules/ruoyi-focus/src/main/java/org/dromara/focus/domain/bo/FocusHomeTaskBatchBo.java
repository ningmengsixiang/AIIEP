package org.dromara.focus.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 家庭任务批量下发入参（POST /focus/family/task/batch，同一批次 batch_id） */
@Data
public class FocusHomeTaskBatchBo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long templateId;

    @NotEmpty(message = "批量任务明细不能为空")
    @Size(max = 50, message = "单次批量下发不超过 50 条")
    @Valid
    private List<FocusHomeTaskSaveBo> items;
}
