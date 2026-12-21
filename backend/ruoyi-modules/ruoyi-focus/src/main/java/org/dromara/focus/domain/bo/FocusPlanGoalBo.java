package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 计划目标新增 / 修改入参（POST / PUT /focus/plan/goal，仅草稿可改）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanGoalBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标ID（修改时必填） */
    private Long id;

    /** 计划ID（新增时必填；修改时可由服务端从目标反查） */
    private Long planId;

    /** 类型（1长期 2短期） */
    @NotBlank(message = "目标类型不能为空")
    @Pattern(regexp = "^[12]$", message = "目标类型不合法（1 长期 / 2 短期）")
    private String goalType;

    /** 关联维度编码 */
    @Size(max = 20, message = "维度编码不能超过 20 字")
    private String dimensionCode;

    /** 目标描述 */
    @NotBlank(message = "目标描述不能为空")
    @Size(max = 500, message = "目标描述不能超过 500 字")
    private String goalDesc;

    /** 基线值（短期必填） */
    @Size(max = 100, message = "基线值不能超过 100 字")
    private String baselineValue;

    /** 目标值（短期必填） */
    @Size(max = 100, message = "目标值不能超过 100 字")
    private String targetValue;

    /** 测量方式（1观察量表 2次数记录 3测试 4其他） */
    @Pattern(regexp = "^[1234]$", message = "测量方式不合法（1 观察量表 / 2 次数记录 / 3 测试 / 4 其他）")
    private String measureMethod;

    /** 评量频次（短期必填） */
    @Size(max = 50, message = "评量频次不能超过 50 字")
    private String measureFreq;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 责任人用户ID（短期必填） */
    private Long ownerUserId;

    /** 状态（1未开始 2进行中 3已达成 4未达成 5已调整 6已取消） */
    @Pattern(regexp = "^[1-6]$", message = "目标状态不合法")
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 备注 */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}