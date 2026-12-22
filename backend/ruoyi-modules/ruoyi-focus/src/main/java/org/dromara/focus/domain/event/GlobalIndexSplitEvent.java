package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 全域主索引拆分 / 回滚事件（E49；action：SPLIT_ORIGINAL / SPLIT_NEW_INDEX / ROLLBACK_MERGE）
 *
 * @param action     动作
 * @param globalId   拆分前所在主索引ID
 * @param linkId     被拆分的挂接ID（回滚合并时为 null）
 * @param targetId   拆分 / 回滚后的目标主索引ID
 * @param operatorId 操作人
 * @author aiep-focus
 */
public record GlobalIndexSplitEvent(String action, Long globalId, Long linkId, Long targetId,
                                    Long operatorId) implements Serializable {
}