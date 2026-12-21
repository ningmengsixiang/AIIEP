package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 评估任务新增 / 修改 / 新建版本入参（POST / PUT /focus/config/task，F12.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessTaskBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务ID（修改时必填；新建版本不传） */
    private Long id;

    /** 维度编码 */
    @NotBlank(message = "所属维度不能为空")
    @Size(max = 20, message = "维度编码不能超过 20 字")
    private String dimensionCode;

    /** 任务编码（创建后不可修改；同编码不同版本视为新版本） */
    @NotBlank(message = "任务编码不能为空")
    @Size(max = 50, message = "任务编码不能超过 50 字")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "任务编码仅支持字母、数字、连字符与下划线")
    private String taskCode;

    /** 任务名称 */
    @NotBlank(message = "任务名称不能为空")
    @Size(max = 100, message = "任务名称不能超过 100 字")
    private String taskName;

    /** 版本（创建后不可修改；同任务编码 + 新版本即新建版本） */
    @NotBlank(message = "版本不能为空")
    @Size(max = 20, message = "版本不能超过 20 字")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "版本仅支持字母、数字、点、连字符与下划线")
    private String version;

    /** 指导语 */
    @Size(max = 500, message = "指导语不能超过 500 字")
    private String guideText;

    /** 表现项选项（逗号分隔，取值 1,2,3,4） */
    @Size(max = 200, message = "表现项选项不能超过 200 字")
    private String resultOptions;

    /** 计分规则编码 */
    @Size(max = 50, message = "计分规则编码不能超过 50 字")
    private String scoreRule;

    /** 权重（0–100） */
    @DecimalMin(value = "0.00", message = "权重不能小于 0")
    @DecimalMax(value = "100.00", message = "权重不能大于 100")
    private BigDecimal weight;

    /** 适用难度级别 */
    @Size(max = 30, message = "适用难度级别不能超过 30 字")
    private String levelCode;

    /** 状态（0正常 1停用，默认 0） */
    private String status;

    /** 排序 */
    private Integer sortOrder;
}