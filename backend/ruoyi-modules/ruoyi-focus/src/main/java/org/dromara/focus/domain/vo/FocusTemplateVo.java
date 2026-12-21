package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 模板配置视图对象（F4.12 / F12.3）
 *
 * @author aiep-focus
 */
@Data
public class FocusTemplateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tplType;
    private String tplTypeName;
    private String tplName;
    private String version;
    private String contentJson;
    /** 锁定字段原文（逗号分隔） */
    private String lockedFields;
    /** 锁定字段列表（强制字段，不可删除） */
    private List<String> lockedFieldList;
    /** 章节数量（content_json.sections.length） */
    private Integer sectionCount;
    private String status;
    private Date createTime;
    private Date updateTime;
}