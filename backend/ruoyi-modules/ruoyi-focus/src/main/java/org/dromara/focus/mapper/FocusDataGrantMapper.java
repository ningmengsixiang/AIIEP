package org.dromara.focus.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusDataGrant;
import org.dromara.focus.domain.vo.FocusDataGrantVo;

/**
 * 跨机构只读授权 Mapper（tenant.excludes 表，查询须显式带 from_tenant_id / to_tenant_id）
 *
 * @author aiep-focus
 */
public interface FocusDataGrantMapper extends BaseMapperPlus<FocusDataGrant, FocusDataGrantVo> {
}