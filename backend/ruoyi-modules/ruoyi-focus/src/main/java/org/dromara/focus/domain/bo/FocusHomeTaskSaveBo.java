package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/** 家庭任务下发入参（POST /focus/family/task） */
@Data
public class FocusHomeTaskSaveBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 短期目标ID（须为当前执行中 IEP 的进行中短期目标） */
    @NotNull(message = "短期目标不能为空")
    private Long goalId;

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 200, message = "任务名称不能超过200字")
    private String title;

    @Size(max = 2000, message = "任务说明不能超过2000字")
    private String description;

    /** 示范图文 / 短视频文件ID */
    private List<String> mediaIds;

    @Size(max = 100, message = "建议频次不能超过100字")
    private String frequency;

    /** 建议时长（分钟） */
    private Integer suggestDurationMin;

    @NotNull(message = "截止日期不能为空")
    private LocalDate dueDate;

    @Size(max = 500, message = "打卡要求不能超过500字")
    private String checkinRequire;

    /** 来源模板ID（可选，批量同模板下发时记录） */
    private Long templateId;

    /** 批量下发时可由后端统一生成，单条下发忽略 */
    private String batchId;
}
