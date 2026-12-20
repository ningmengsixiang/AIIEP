package org.dromara.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.demo.domain.TestOrder;
import org.dromara.demo.domain.TestOrderItem;
import org.dromara.demo.domain.bo.TestOrderBo;
import org.dromara.demo.domain.bo.TestOrderItemBo;
import org.dromara.demo.domain.vo.TestOrderItemVo;
import org.dromara.demo.domain.vo.TestOrderVo;
import org.dromara.demo.mapper.TestOrderItemMapper;
import org.dromara.demo.mapper.TestOrderMapper;
import org.dromara.demo.service.ITestOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.util.Collection;
import java.util.List;

/**
 * 测试主从(订单)Service业务层处理
 */
@RequiredArgsConstructor
@Service
public class TestOrderServiceImpl implements ITestOrderService {

    private final TestOrderMapper baseMapper;
    private final TestOrderItemMapper itemMapper;

    @Override
    public TestOrderVo queryById(Long id) {
        TestOrderVo vo = baseMapper.selectVoById(id);
        if (vo != null) {
            vo.setItems(queryItems(id));
        }
        return vo;
    }

    @Override
    public TableDataInfo<TestOrderVo> queryPageList(TestOrderBo bo, PageQuery pageQuery) {
        Page<TestOrderVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return TableDataInfo.build(result);
    }

    private LambdaQueryWrapper<TestOrder> buildQueryWrapper(TestOrderBo bo) {
        LambdaQueryWrapper<TestOrder> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getOrderNo()), TestOrder::getOrderNo, bo.getOrderNo());
        lqw.like(StringUtils.isNotBlank(bo.getTitle()), TestOrder::getTitle, bo.getTitle());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), TestOrder::getStatus, bo.getStatus());
        lqw.ge(StringUtils.isNotBlank(bo.getBeginOrderDate()), TestOrder::getOrderDate, bo.getBeginOrderDate());
        lqw.le(StringUtils.isNotBlank(bo.getEndOrderDate()), TestOrder::getOrderDate, bo.getEndOrderDate());
        lqw.orderByDesc(TestOrder::getId);
        return lqw;
    }

    private List<TestOrderItemVo> queryItems(Long orderId) {
        LambdaQueryWrapper<TestOrderItem> lqw = Wrappers.lambdaQuery();
        lqw.eq(TestOrderItem::getOrderId, orderId);
        lqw.orderByAsc(TestOrderItem::getSort);
        return itemMapper.selectVoList(lqw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(TestOrderBo bo) {
        TestOrder order = buildOrder(bo);
        boolean flag = baseMapper.insert(order) > 0;
        if (flag) {
            bo.setId(order.getId());
            saveItems(order.getId(), bo.getItems());
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(TestOrderBo bo) {
        TestOrder order = buildOrder(bo);
        order.setId(bo.getId());
        boolean flag = baseMapper.updateById(order) > 0;
        if (flag) {
            itemMapper.delete(Wrappers.<TestOrderItem>lambdaQuery().eq(TestOrderItem::getOrderId, bo.getId()));
            saveItems(bo.getId(), bo.getItems());
        }
        return flag;
    }

    private TestOrder buildOrder(TestOrderBo bo) {
        List<TestOrderItemBo> items = bo.getItems();
        if (items == null || items.isEmpty()) {
            throw new ServiceException("订单明细不能为空");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (TestOrderItemBo item : items) {
            total = total.add(itemAmount(item));
        }
        TestOrder order = new TestOrder();
        order.setOrderNo(bo.getOrderNo());
        order.setTitle(bo.getTitle());
        order.setSupplier(bo.getSupplier());
        order.setOrderDate(Date.valueOf(bo.getOrderDate()));
        order.setStatus(bo.getStatus());
        order.setRemark(bo.getRemark());
        order.setTotalAmount(total);
        return order;
    }

    private void saveItems(Long orderId, List<TestOrderItemBo> items) {
        int sort = 1;
        for (TestOrderItemBo itemBo : items) {
            TestOrderItem item = new TestOrderItem();
            item.setOrderId(orderId);
            item.setProductName(itemBo.getProductName());
            item.setSpec(itemBo.getSpec());
            item.setQuantity(itemBo.getQuantity());
            item.setPrice(itemBo.getPrice());
            item.setAmount(itemAmount(itemBo));
            item.setSort(sort++);
            itemMapper.insert(item);
        }
    }

    private BigDecimal itemAmount(TestOrderItemBo item) {
        if (StringUtils.isBlank(item.getProductName())) {
            throw new ServiceException("明细产品名称不能为空");
        }
        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new ServiceException("明细数量必须大于 0");
        }
        if (item.getPrice() == null || item.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("明细单价不能为负数");
        }
        return item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        itemMapper.delete(Wrappers.<TestOrderItem>lambdaQuery().in(TestOrderItem::getOrderId, ids));
        return baseMapper.deleteByIds(ids) > 0;
    }
}
