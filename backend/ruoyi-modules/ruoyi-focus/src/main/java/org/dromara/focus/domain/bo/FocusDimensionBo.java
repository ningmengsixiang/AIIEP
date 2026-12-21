package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 评估维度新增 / 修改入参（POST / PUT /focus/config/dimension，F12.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusDimensionBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 维度ID（修改时必填） */
    private Long id;

    /** 维度编码（创建后不可修改） */
    @NotBlank(message = "维度编码不能为空")
    @Size(max = 20, message = "维度编码不能超过 20 字")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "维度编码仅支持字母、数字、连字符与下划线")
    private String dimensionCode;

    /** 维度名称 */
    @NotBlank(message = "维度名称不能为空")
    @Size(max = 50, message = "维度名称不能超过 50 字")
    private String dimensionName;

    /** 排序 */
    private Integer sortOrder;

    /** 维度说明 */
    @Size(max = 500, message = "维度说明不能超过 500 字")
    private String description;

    /** 状态（0正常 1停用，默认 0） */
    private String status;
}