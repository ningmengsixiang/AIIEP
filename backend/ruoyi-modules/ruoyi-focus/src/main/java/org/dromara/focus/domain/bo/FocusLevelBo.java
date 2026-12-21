package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 关卡库新增 / 修改入参（POST / PUT /focus/config/level）
 *
 * @author aiep-focus
 */
@Data
public class FocusLevelBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String levelCode;
    private String levelName;
    /** 目标维度（逗号分隔） */
    private String dimensions;
    private String difficulty;
    private String playDesc;
    private Integer durationSec;
    private String ageRange;
    private String assetVersion;
    private String gameType;
    private String status;
    private Integer sortOrder;
    private String remark;
}
