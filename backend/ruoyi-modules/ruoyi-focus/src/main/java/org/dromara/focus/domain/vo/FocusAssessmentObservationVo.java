package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 评估报告专业观察记录条目（来自评估明细备注，标注来源，F3.4 / F3.7）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentObservationVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dimensionCode;
    private String dimensionName;
    private String itemKey;
    private String itemName;
    private String resultLevel;
    private String dataSource;
    private String dataSourceLabel;
    private String remark;
    private String recorderName;
    private Date recordTime;
}
