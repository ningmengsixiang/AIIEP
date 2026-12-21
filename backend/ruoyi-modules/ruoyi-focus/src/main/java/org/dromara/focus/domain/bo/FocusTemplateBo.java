package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 模板配置新增 / 修改入参（POST / PUT /focus/config/template，F4.12 / F12.3）
 *
 * <p>模板内容 {@code contentJson} 采用结构化章节 JSON：
 * {@code {"engine":"html","sections":[{"key":"basic","title":"基本信息","description":"说明","fields":["child_name"]}]}}。
 * 新增时 {@code lockedFields} 必须包含该模板类型的系统强制字段；修改时强制字段不可删除或修改，
 * 且 {@code contentJson} 章节中必须保留全部强制字段。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusTemplateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID（修改时使用） */
    private Long id;

    /** 模板类型（1 IEP 2 报告 3 评估表 4 同意书 5 家长版报告） */
    @NotBlank(message = "模板类型不能为空")
    @Pattern(regexp = "^[1-5]$", message = "模板类型只能为 1 IEP / 2 报告 / 3 评估表 / 4 同意书 / 5 家长版报告")
    private String tplType;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 100, message = "模板名称不能超过 100 字")
    private String tplName;

    /** 版本（同类型下唯一，创建后不可修改） */
    @NotBlank(message = "版本不能为空")
    @Size(max = 20, message = "版本不能超过 20 字")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "版本仅支持字母、数字、点、连字符与下划线")
    private String version;

    /** 模板内容 JSON（sections 章节数组；可调整章节顺序与说明文字，强制字段不可删） */
    @NotBlank(message = "模板内容不能为空")
    @Size(max = 20000, message = "模板内容不能超过 20000 字")
    private String contentJson;

    /** 锁定字段（强制字段，逗号分隔；新增时须包含系统基线，修改时不可删除或修改） */
    @Size(max = 500, message = "锁定字段不能超过 500 字")
    private String lockedFields;

    /** 状态（0正常 1停用，默认 0） */
    private String status;
}