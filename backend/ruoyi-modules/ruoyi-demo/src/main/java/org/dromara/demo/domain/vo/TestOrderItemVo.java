package org.dromara.demo.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.demo.domain.TestOrderItem;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 测试主从(订单明细)视图对象 test_order_item
 */
@Data
@AutoMapper(target = TestOrderItem.class)
public class TestOrderItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long orderId;

    private String productName;

    private String spec;

    private Integer quantity;

    private BigDecimal price;

    private BigDecimal amount;

    private Integer sort;

}
