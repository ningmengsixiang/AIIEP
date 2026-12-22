package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 报告签发领域事件（E13：报告签发后发布，供后续导出 / 家长端 / 统计订阅）。
 *
 * @param tenantId 租户编号
 * @param reportId 报告ID
 * @param reportNo 报告编号
 * @param childId  儿童ID
 * @author aiep-focus
 */
public record ReportSignedEvent(String tenantId, Long reportId, String reportNo, Long childId) implements Serializable {
}