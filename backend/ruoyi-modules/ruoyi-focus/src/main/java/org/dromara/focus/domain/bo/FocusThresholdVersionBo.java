package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 阈值版本新增入参（POST /focus/config/threshold，F12.2）
 *
 * <p>新建版本一律为「未校准」（calibrated=0），须经校准接口标记后才视为已校准。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusThresholdVersionBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本编码 */
    @NotBlank(message = "版本编码不能为空")
    @Size(max = 20, message = "版本编码不能超过 20 字")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "版本编码仅支持字母、数字、点、连字符与下划线")
    private String versionCode;

    /** 版本名称 */
    @Size(max = 100, message = "版本名称不能超过 100 字")
    private String versionName;

    /** 权重、分档、阈值 JSON 对象 */
    @NotBlank(message = "阈值规则不能为空")
    @Size(max = 10000, message = "阈值规则不能超过 10000 字")
    private String rulesJson;

    /** 状态（0正常 1停用，默认 0） */
    private String status;
}