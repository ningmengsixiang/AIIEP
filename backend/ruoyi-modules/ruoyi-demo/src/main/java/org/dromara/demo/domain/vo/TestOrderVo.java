package org.dromara.demo.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.demo.domain.TestOrder;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 测试主从(订单)视图对象 test_order
 */
@Data
@AutoMapper(target = TestOrder.class)
public class TestOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private String orderNo;

    private String title;

    private String supplier;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date orderDate;

    private String status;

    private BigDecimal totalAmount;

    private String remark;

    private Date createTime;

    private List<TestOrderItemVo> items;

}
