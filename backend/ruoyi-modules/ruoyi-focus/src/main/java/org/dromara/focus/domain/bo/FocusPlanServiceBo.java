package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 计划支持服务新增 / 修改入参（POST / PUT /focus/plan/service，仅草稿可改）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanServiceBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 服务ID（修改时必填） */
    private Long id;

    /** 计划ID（新增时必填；修改时可由服务端从服务反查） */
    private Long planId;

    /** 服务类型（1教育训练 2康复训练 3康复医疗 4辅助器具 5心理支持 6家庭支持 7其他） */
    @NotBlank(message = "服务类型不能为空")
    @Pattern(regexp = "^[1-7]$", message = "服务类型不合法（1–7）")
    private String serviceType;

    /** 服务名称 */
    @NotBlank(message = "服务名称不能为空")
    @Size(max = 100, message = "服务名称不能超过 100 字")
    private String serviceName;

    /** 频次说明 */
    @Size(max = 50, message = "频次说明不能超过 50 字")
    private String freqDesc;

    /** 单次时长（分钟） */
    @Min(value = 1, message = "单次时长至少 1 分钟")
    @Max(value = 1440, message = "单次时长不能超过 1440 分钟")
    private Integer durationMin;

    /** 提供方 / 实施人 */
    @Size(max = 100, message = "提供方不能超过 100 字")
    private String provider;

    /** 场所 */
    @Size(max = 50, message = "场所不能超过 50 字")
    private String place;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 备注 */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}