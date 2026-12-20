package org.dromara.demo.domain.bo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 测试主从(订单明细)业务对象 test_order_item
 */
@Data
public class TestOrderItemBo {

    private String productName;

    private String spec;

    private Integer quantity;

    private BigDecimal price;
}
