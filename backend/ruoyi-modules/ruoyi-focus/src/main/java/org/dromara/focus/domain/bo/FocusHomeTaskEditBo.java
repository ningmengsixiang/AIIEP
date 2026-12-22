package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/** 家庭任务编辑入参（PUT /focus/family/task/{id}，仅待打卡任务可改说明 / 截止等） */
@Data
public class FocusHomeTaskEditBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @Size(max = 200, message = "任务名称不能超过200字")
    private String title;

    @Size(max = 2000, message = "任务说明不能超过2000字")
    private String description;

    private List<String> mediaIds;

    @Size(max = 100, message = "建议频次不能超过100字")
    private String frequency;

    private Integer suggestDurationMin;

    private LocalDate dueDate;

    @Size(max = 500, message = "打卡要求不能超过500字")
    private String checkinRequire;
}
