package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 新建计划草稿入参（POST /focus/plan/draft，F4.1–F4.3）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanCreateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 计划类型（1 IEP / 2 IRP / 3 送教上门教育康复方案） */
    @NotBlank(message = "计划类型不能为空")
    @Pattern(regexp = "^[123]$", message = "计划类型不合法（1 IEP / 2 IRP / 3 送教上门）")
    private String planType;

    /** 周期开始日期 */
    @NotNull(message = "周期开始日期不能为空")
    private LocalDate cycleStart;

    /** 周期结束日期 */
    @NotNull(message = "周期结束日期不能为空")
    private LocalDate cycleEnd;

    /** 引用评估ID（必须为已完成复核的评估） */
    @NotNull(message = "引用评估不能为空")
    private Long sourceAssessmentId;

    /** 现状与需求摘要 / 实施安排 */
    @Size(max = 2000, message = "现状摘要不能超过 2000 字")
    private String summary;

    /** 下次评量日期 */
    private LocalDate nextReviewDate;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}