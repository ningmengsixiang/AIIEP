package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 阶段评量详情 VO（主表 + 评量项快照）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FocusStageReviewDetailVo extends FocusStageReviewVo {

    private static final long serialVersionUID = 1L;

    private List<FocusStageReviewItemVo> items;
}