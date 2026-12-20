package org.dromara.demo.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 测试主从(订单明细)对象 test_order_item
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("test_order_item")
public class TestOrderItem extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /**
     * 订单id
     */
    private Long orderId;

    /**
     * 产品名称
     */
    private String productName;

    /**
     * 规格型号
     */
    private String spec;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 单价
     */
    private BigDecimal price;

    /**
     * 金额
     */
    private BigDecimal amount;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 删除标志
     */
    @TableLogic
    private Long delFlag;

}
