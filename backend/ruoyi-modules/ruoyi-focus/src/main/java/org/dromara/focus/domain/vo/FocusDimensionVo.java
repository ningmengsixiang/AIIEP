package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 评估维度树视图对象（维度 + 其下评估任务，F12.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusDimensionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String dimensionCode;
    private String dimensionName;
    private Integer sortOrder;
    private String description;
    private String status;
    private Integer taskCount;
    private List<FocusAssessTaskVo> tasks;
    private Date createTime;
    private Date updateTime;
}