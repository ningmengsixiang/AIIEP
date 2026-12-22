package org.dromara.focus.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusChildGlobalIndex;
import org.dromara.focus.domain.vo.FocusGlobalIndexVo;

/**
 * 全域儿童主索引 Mapper（平台级表，查询显式带 tenant_id=000000）
 *
 * @author aiep-focus
 */
public interface FocusChildGlobalIndexMapper extends BaseMapperPlus<FocusChildGlobalIndex, FocusGlobalIndexVo> {
}