package org.dromara.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.TestSearch;
import org.dromara.demo.domain.bo.TestSearchBo;
import org.dromara.demo.domain.vo.TestSearchVo;
import org.dromara.demo.mapper.TestSearchMapper;
import org.dromara.demo.service.ITestSearchService;
import org.springframework.stereotype.Service;

import java.util.Collection;

/**
 * 测试搜索Service业务层处理
 */
@RequiredArgsConstructor
@Service
public class TestSearchServiceImpl implements ITestSearchService {

    private final TestSearchMapper baseMapper;

    @Override
    public TestSearchVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<TestSearchVo> queryPageList(TestSearchBo bo, PageQuery pageQuery) {
        Page<TestSearchVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return TableDataInfo.build(result);
    }

    private LambdaQueryWrapper<TestSearch> buildQueryWrapper(TestSearchBo bo) {
        LambdaQueryWrapper<TestSearch> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getSearchKey()), TestSearch::getSearchKey, bo.getSearchKey());
        lqw.like(StringUtils.isNotBlank(bo.getSubject()), TestSearch::getSubject, bo.getSubject());
        lqw.eq(StringUtils.isNotBlank(bo.getCategory()), TestSearch::getCategory, bo.getCategory());
        lqw.eq(StringUtils.isNotBlank(bo.getLevel()), TestSearch::getLevel, bo.getLevel());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), TestSearch::getStatus, bo.getStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getSource()), TestSearch::getSource, bo.getSource());
        lqw.eq(StringUtils.isNotBlank(bo.getRegion()), TestSearch::getRegion, bo.getRegion());
        lqw.eq(bo.getDeptId() != null, TestSearch::getDeptId, bo.getDeptId());
        lqw.eq(bo.getUserId() != null, TestSearch::getUserId, bo.getUserId());
        lqw.ge(bo.getAmountMin() != null, TestSearch::getAmount, bo.getAmountMin());
        lqw.le(bo.getAmountMax() != null, TestSearch::getAmount, bo.getAmountMax());
        lqw.ge(bo.getScoreMin() != null, TestSearch::getScore, bo.getScoreMin());
        lqw.eq(StringUtils.isNotBlank(bo.getUrgent()), TestSearch::getUrgent, bo.getUrgent());
        lqw.like(StringUtils.isNotBlank(bo.getTags()), TestSearch::getTags, bo.getTags());
        lqw.ge(StringUtils.isNotBlank(bo.getBeginTime()), TestSearch::getCreateTime, bo.getBeginTime() + " 00:00:00");
        lqw.le(StringUtils.isNotBlank(bo.getEndTime()), TestSearch::getCreateTime, bo.getEndTime() + " 23:59:59");
        lqw.orderByDesc(TestSearch::getId);
        return lqw;
    }

    @Override
    public Boolean insertByBo(TestSearchBo bo) {
        TestSearch add = MapstructUtils.convert(bo, TestSearch.class);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(TestSearchBo bo) {
        TestSearch update = MapstructUtils.convert(bo, TestSearch.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
