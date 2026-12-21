package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 阶段评量项 VO（含目标快照与训练参考数据）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long reviewId;
    private Long goalId;
    private String goalNo;
    private String goalDesc;
    /** 达成程度（1达成 2部分达成 3未达成 4不再适用；未评时为空，无默认值） */
    private String achieveLevel;
    private String basis;
    private String suggestion;
    /** 训练参考数据快照（训练次数 / 分钟等） */
    private Map<String, Object> dataSnapshot;
    private Integer sortOrder;
}