package org.dromara.demo.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.demo.domain.TestOrderItem;
import org.dromara.demo.domain.vo.TestOrderItemVo;

/**
 * 测试主从(订单明细)Mapper接口
 */
public interface TestOrderItemMapper extends BaseMapperPlus<TestOrderItem, TestOrderItemVo> {
}
