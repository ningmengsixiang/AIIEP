package org.dromara.focus.mapper;

import org.dromara.focus.domain.FocusNumberSeq;

/**
 * 业务编号序列 Mapper（SQL 见 resources/mapper/focus/FocusNumberSeqMapper.xml）
 *
 * @author aiep-focus
 */
public interface FocusNumberSeqMapper {

    /**
     * 原子自增并回填新值：INSERT ... ON DUPLICATE KEY UPDATE current_val = LAST_INSERT_ID(current_val + 1)。
     *
     * <p>入参需带 id / tenantId / prefix / period；执行后 {@code currentVal} 为本次分配的序号。
     * 并发安全由唯一键 uk_seq(tenant_id, prefix, period) 保证。</p>
     *
     * @param seq 序列参数（同时作为回填载体）
     * @return 影响行数
     */
    int nextVal(FocusNumberSeq seq);
}