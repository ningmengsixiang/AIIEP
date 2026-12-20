package org.dromara.demo.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.demo.domain.TestSearch;

import java.math.BigDecimal;

/**
 * 测试搜索业务对象 test_search
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = TestSearch.class, reverseConvertGenerate = false)
public class TestSearchBo extends BaseEntity {

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    @NotBlank(message = "事项编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String searchKey;

    @NotBlank(message = "事项主题不能为空", groups = {AddGroup.class, EditGroup.class})
    private String subject;

    private String category;

    private String level;

    private String status;

    private String source;

    private String region;

    private Long deptId;

    private Long userId;

    private BigDecimal amount;

    private Integer score;

    private String urgent;

    private String tags;

    /**
     * 金额下限(查询用)
     */
    private BigDecimal amountMin;

    /**
     * 金额上限(查询用)
     */
    private BigDecimal amountMax;

    /**
     * 评分下限(查询用)
     */
    private Integer scoreMin;

    /**
     * 创建时间起(查询用)
     */
    private String beginTime;

    /**
     * 创建时间止(查询用)
     */
    private String endTime;

}
