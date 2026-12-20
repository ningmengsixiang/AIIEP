package org.dromara.demo.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.bo.TestOrderBo;
import org.dromara.demo.domain.vo.TestOrderVo;

import java.util.Collection;

/**
 * 测试主从(订单)Service接口
 */
public interface ITestOrderService {

    TestOrderVo queryById(Long id);

    TableDataInfo<TestOrderVo> queryPageList(TestOrderBo bo, PageQuery pageQuery);

    Boolean insertByBo(TestOrderBo bo);

    Boolean updateByBo(TestOrderBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids);
}
