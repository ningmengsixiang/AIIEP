package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 训练场次更正申请入参（POST /focus/session/{id}/correct，DDD correct(applyCmd)）。
 *
 * <p>更正只留痕不覆盖原值：原场次 metrics_json 保持不变，申请原因与更正指标写入审计日志，
 * 并在场次详情 corrections 中回显。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionCorrectBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 更正原因 */
    @NotBlank(message = "更正原因不能为空")
    @Size(max = 200, message = "更正原因不能超过 200 字")
    private String reason;

    /** 更正后的指标 */
    @NotNull(message = "更正后的指标不能为空")
    private Map<String, Object> correctedMetrics;
}