package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 发起评估入参（POST /focus/assessment/start，F3.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentStartBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 类型（1基线 2阶段 3复评） */
    @NotBlank(message = "评估类型不能为空")
    @Pattern(regexp = "^[123]$", message = "评估类型不合法（1基线 / 2阶段 / 3复评）")
    private String assessType;

    /** 评估日期 */
    @NotNull(message = "评估日期不能为空")
    private LocalDate assessDate;

    /** 评估人ID */
    @NotNull(message = "评估人不能为空")
    private Long assessorId;

    /** 来源（1设备采集 2专业观察 3模拟数据；缺省 2 专业观察） */
    @Pattern(regexp = "^[123]$", message = "数据来源不合法（1设备采集 / 2专业观察 / 3模拟数据）")
    private String dataSource;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}
