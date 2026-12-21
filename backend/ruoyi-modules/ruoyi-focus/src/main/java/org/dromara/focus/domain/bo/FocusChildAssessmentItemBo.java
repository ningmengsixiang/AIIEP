package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 儿童端记录评估表现入参（POST /focus/child-api/assess/{id}/item，F3.11）
 *
 * <p>只接受任务ID与表现等级；表现项键由服务端固定为 {@code child:{taskId}}，
 * 来源固定为专业观察（2），避免儿童端覆盖管理端其他表现项。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildAssessmentItemBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评估任务ID */
    @NotNull(message = "评估任务不能为空")
    private Long taskId;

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

    /** 轮次（缺省 1） */
    @Min(value = 1, message = "轮次不能小于 1")
    private Integer rounds;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}
