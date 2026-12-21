package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 关卡库视图（GET /focus/config/level）
 *
 * @author aiep-focus
 */
@Data
public class FocusLevelVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String levelCode;
    private String levelName;
    private String dimensions;
    /** 维度名称（按维度编码关联翻译，逗号分隔） */
    private String dimensionName;
    private String difficulty;
    private String playDesc;
    private Integer durationSec;
    private String ageRange;
    private String assetVersion;
    private String gameType;
    private String status;
    private Integer sortOrder;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
