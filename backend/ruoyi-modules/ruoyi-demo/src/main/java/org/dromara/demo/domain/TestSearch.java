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
 * 测试搜索对象 test_search
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("test_search")
public class TestSearch extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /**
     * 事项编号
     */
    private String searchKey;

    /**
     * 事项主题
     */
    private String subject;

    /**
     * 事项类别
     */
    private String category;

    /**
     * 优先级
     */
    private String level;

    /**
     * 状态
     */
    private String status;

    /**
     * 来源
     */
    private String source;

    /**
     * 所属地区
     */
    private String region;

    /**
     * 归属部门
     */
    private Long deptId;

    /**
     * 负责人
     */
    private Long userId;

    /**
     * 金额
     */
    private BigDecimal amount;

    /**
     * 评分
     */
    private Integer score;

    /**
     * 是否加急
     */
    private String urgent;

    /**
     * 标签
     */
    private String tags;

    /**
     * 删除标志
     */
    @TableLogic
    private Long delFlag;

}
