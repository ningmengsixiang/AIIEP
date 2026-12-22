package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 全域主索引合并事件（E48，同事务发布；合并审计快照ID随事件携带）
 *
 * @param primaryId     保留主索引ID
 * @param secondaryId   被合并主索引ID
 * @param operatorId    操作人
 * @param mergeAuditId  合并审计行ID（回滚快照关联键）
 * @param movedLinks    迁移的有效挂接数
 * @author aiep-focus
 */
public record GlobalIndexMergedEvent(Long primaryId, Long secondaryId, Long operatorId,
                                     Long mergeAuditId, Integer movedLinks) implements Serializable {
}