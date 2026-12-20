package org.dromara.demo.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDate;
import java.util.List;

/**
 * 测试主从(订单)业务对象 test_order
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TestOrderBo extends BaseEntity {

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    @NotBlank(message = "订单编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String orderNo;

    @NotBlank(message = "订单标题不能为空", groups = {AddGroup.class, EditGroup.class})
    private String title;

    private String supplier;

    @NotNull(message = "下单日期不能为空", groups = {AddGroup.class, EditGroup.class})
    private LocalDate orderDate;

    @NotBlank(message = "状态不能为空", groups = {AddGroup.class, EditGroup.class})
    private String status;

    private String remark;

    /**
     * 订单明细
     */
    private List<TestOrderItemBo> items;

    /**
     * 下单日期起(查询用)
     */
    private String beginOrderDate;

    /**
     * 下单日期止(查询用)
     */
    private String endOrderDate;

}
