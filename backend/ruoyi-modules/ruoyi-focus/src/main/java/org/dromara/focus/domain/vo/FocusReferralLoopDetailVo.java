package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** 转介闭环详情：主信息 + 全量事件时间线 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FocusReferralLoopDetailVo extends FocusReferralLoopVo {
    private List<FocusReferralEventVo> events;
}
