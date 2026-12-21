package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 更新计划草稿基础信息入参（PUT /focus/plan/draft，仅草稿可改）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanUpdateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 计划ID */
    @NotNull(message = "计划ID不能为空")
    private Long id;

    /** 周期开始日期 */
    @NotNull(message = "周期开始日期不能为空")
    private LocalDate cycleStart;

    /** 周期结束日期 */
    @NotNull(message = "周期结束日期不能为空")
    private LocalDate cycleEnd;

    /** 引用评估ID */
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