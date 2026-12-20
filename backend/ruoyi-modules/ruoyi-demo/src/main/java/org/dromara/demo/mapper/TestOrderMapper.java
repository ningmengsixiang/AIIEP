package org.dromara.demo.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.demo.domain.TestOrder;
import org.dromara.demo.domain.vo.TestOrderVo;

/**
 * 测试主从(订单)Mapper接口
 */
public interface TestOrderMapper extends BaseMapperPlus<TestOrder, TestOrderVo> {
}
