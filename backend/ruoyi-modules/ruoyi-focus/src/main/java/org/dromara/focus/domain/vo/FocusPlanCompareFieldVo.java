package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 版本差异字段项
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanCompareFieldVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String field;
    private String label;
    private String oldValue;
    private String newValue;
    private Boolean changed;
}