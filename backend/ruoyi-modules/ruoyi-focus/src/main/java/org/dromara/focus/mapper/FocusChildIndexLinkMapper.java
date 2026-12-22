package org.dromara.focus.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusChildIndexLink;
import org.dromara.focus.domain.vo.FocusGlobalIndexLinkVo;

/**
 * 主索引挂接 Mapper（平台级表，显式按 global_id / tenant_id 过滤）
 *
 * @author aiep-focus
 */
public interface FocusChildIndexLinkMapper extends BaseMapperPlus<FocusChildIndexLink, FocusGlobalIndexLinkVo> {
}