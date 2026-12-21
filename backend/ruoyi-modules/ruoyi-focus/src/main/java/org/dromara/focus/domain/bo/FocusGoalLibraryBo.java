package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 目标库新增 / 修改入参（POST / PUT /focus/config/goal-library，F4.4 / F12.3）
 *
 * <p>目标库按维度、年龄段、难度维护；基线提示 / 目标提示可选。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGoalLibraryBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID（修改 / 删除时使用） */
    private Long id;

    /** 所属维度编码 */
    @NotBlank(message = "所属维度不能为空")
    @Size(max = 20, message = "维度编码不能超过 20 字")
    private String dimensionCode;

    /** 适用年龄段（如 4-6） */
    @NotBlank(message = "年龄段不能为空")
    @Size(max = 20, message = "年龄段不能超过 20 字")
    private String ageRange;

    /** 难度（1 L1 2 L2 3 L3） */
    @NotBlank(message = "难度不能为空")
    @Pattern(regexp = "^[1-3]$", message = "难度只能为 1 L1 / 2 L2 / 3 L3")
    private String difficulty;

    /** 目标描述 */
    @NotBlank(message = "目标描述不能为空")
    @Size(max = 500, message = "目标描述不能超过 500 字")
    private String goalDesc;

    /** 基线提示 */
    @Size(max = 200, message = "基线提示不能超过 200 字")
    private String baselineHint;

    /** 目标提示 */
    @Size(max = 200, message = "目标提示不能超过 200 字")
    private String targetHint;

    /** 测量方法（1 观察量表 2 次数记录 3 测试 4 其他） */
    @NotBlank(message = "测量方法不能为空")
    @Pattern(regexp = "^[1-4]$", message = "测量方法只能为 1 观察量表 / 2 次数记录 / 3 测试 / 4 其他")
    private String measureMethod;

    /** 测量频次 */
    @NotBlank(message = "评量频次不能为空")
    @Size(max = 50, message = "评量频次不能超过 50 字")
    private String measureFreq;

    /** 状态（0正常 1停用，默认 0） */
    private String status;

    /** 排序 */
    private Integer sortOrder;
}