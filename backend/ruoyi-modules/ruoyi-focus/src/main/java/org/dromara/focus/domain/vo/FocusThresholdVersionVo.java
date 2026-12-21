package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 阈值版本视图对象（F12.2）
 *
 * @author aiep-focus
 */
@Data
public class FocusThresholdVersionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String versionCode;
    private String versionName;
    /** 是否已校准（0未校准 1已校准） */
    private String calibrated;
    /** 权重、分档、阈值 JSON */
    private String rulesJson;
    private String status;
    private Date createTime;
    private Date updateTime;
}