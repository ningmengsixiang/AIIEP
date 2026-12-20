package org.dromara.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.TestContract;
import org.dromara.demo.domain.bo.TestContractBo;
import org.dromara.demo.domain.vo.TestContractVo;
import org.dromara.demo.mapper.TestContractMapper;
import org.dromara.demo.service.ITestContractService;
import org.springframework.stereotype.Service;

import java.util.Collection;

/**
 * 测试复杂表单(合同)Service业务层处理
 */
@RequiredArgsConstructor
@Service
public class TestContractServiceImpl implements ITestContractService {

    private final TestContractMapper baseMapper;

    @Override
    public TestContractVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<TestContractVo> queryPageList(TestContractBo bo, PageQuery pageQuery) {
        Page<TestContractVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return TableDataInfo.build(result);
    }

    private LambdaQueryWrapper<TestContract> buildQueryWrapper(TestContractBo bo) {
        LambdaQueryWrapper<TestContract> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getContractNo()), TestContract::getContractNo, bo.getContractNo());
        lqw.like(StringUtils.isNotBlank(bo.getContractName()), TestContract::getContractName, bo.getContractName());
        lqw.eq(StringUtils.isNotBlank(bo.getContractType()), TestContract::getContractType, bo.getContractType());
        lqw.eq(StringUtils.isNotBlank(bo.getContractStatus()), TestContract::getContractStatus, bo.getContractStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getRiskLevel()), TestContract::getRiskLevel, bo.getRiskLevel());
        lqw.ge(StringUtils.isNotBlank(bo.getBeginSignDate()), TestContract::getSignDate, bo.getBeginSignDate());
        lqw.le(StringUtils.isNotBlank(bo.getEndSignDate()), TestContract::getSignDate, bo.getEndSignDate());
        lqw.orderByDesc(TestContract::getId);
        return lqw;
    }

    @Override
    public Boolean insertByBo(TestContractBo bo) {
        TestContract add = MapstructUtils.convert(bo, TestContract.class);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(TestContractBo bo) {
        TestContract update = MapstructUtils.convert(bo, TestContract.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
