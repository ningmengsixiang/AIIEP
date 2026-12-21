package org.dromara.focus.domain.event;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 阶段评量确认领域事件（E10：复核通过 auditPass 后发布）
 *
 * @param tenantId    租户编号
 * @param reviewId    阶段评量ID
 * @param planId      计划ID
 * @param overallRate 达成率参考值（%）
 * @author aiep-focus
 */
public record StageReviewConfirmedEvent(String tenantId, Long reviewId, Long planId,
                                        BigDecimal overallRate) implements Serializable {
}