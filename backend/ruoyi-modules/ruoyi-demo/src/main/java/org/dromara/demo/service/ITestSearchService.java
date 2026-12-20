package org.dromara.demo.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.bo.TestSearchBo;
import org.dromara.demo.domain.vo.TestSearchVo;

import java.util.Collection;

/**
 * 测试搜索Service接口
 */
public interface ITestSearchService {

    TestSearchVo queryById(Long id);

    TableDataInfo<TestSearchVo> queryPageList(TestSearchBo bo, PageQuery pageQuery);

    Boolean insertByBo(TestSearchBo bo);

    Boolean updateByBo(TestSearchBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids);
}
