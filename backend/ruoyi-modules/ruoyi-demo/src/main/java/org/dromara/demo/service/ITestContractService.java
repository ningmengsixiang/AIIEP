package org.dromara.demo.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.bo.TestContractBo;
import org.dromara.demo.domain.vo.TestContractVo;

import java.util.Collection;

/**
 * 测试复杂表单(合同)Service接口
 */
public interface ITestContractService {

    TestContractVo queryById(Long id);

    TableDataInfo<TestContractVo> queryPageList(TestContractBo bo, PageQuery pageQuery);

    Boolean insertByBo(TestContractBo bo);

    Boolean updateByBo(TestContractBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids);
}
