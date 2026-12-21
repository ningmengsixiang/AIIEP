package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 评估明细保存入参（POST /focus/assessment/{id}/item，F3.3 / F3.4）
 *
 * <p>同 item_key 覆盖；不传 item_key 时按任务编码自动生成序号键。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentItemBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评估任务ID */
    @NotNull(message = "评估任务不能为空")
    private Long taskId;

    /** 表现项键（同评估内唯一；缺省自动生成） */
    @Size(max = 50, message = "表现项键不能超过 50 字")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "表现项键仅支持字母、数字、点、冒号、连字符与下划线")
    private String itemKey;

    /** 表现项名称 */
    @NotBlank(message = "表现项名称不能为空")
    @Size(max = 100, message = "表现项名称不能超过 100 字")
    private String itemName;

    /** 结果等级（1独立完成 2提示下完成 3未能完成 4未评估） */
    @NotBlank(message = "结果等级不能为空")
    @Pattern(regexp = "^[1-4]$", message = "结果等级不合法（1独立完成 / 2提示下完成 / 3未能完成 / 4未评估）")
    private String resultLevel;

    /** 提示等级（0无提示 1语言提示 2手势提示 3肢体辅助；缺省 0） */
    @Pattern(regexp = "^[0-3]$", message = "提示等级不合法（0无提示 / 1语言 / 2手势 / 3肢体辅助）")
    private String promptLevel;

    /** 反应时（毫秒） */
    @Min(value = 0, message = "反应时不能为负数")
    private Integer reactionMs;

    /** 轮次 */
    @Min(value = 0, message = "轮次不能为负数")
    private Integer rounds;

    /** 来源（1设备采集 2专业观察；缺省 2） */
    @Pattern(regexp = "^[12]$", message = "明细来源不合法（1设备采集 / 2专业观察）")
    private String dataSource;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}
