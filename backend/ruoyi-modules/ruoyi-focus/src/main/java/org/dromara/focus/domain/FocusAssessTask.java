package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.math.BigDecimal;

/**
 * 评估任务配置（表 focus_assess_task）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_assess_task")
public class FocusAssessTask extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 维度编码 */
    private String dimensionCode;

    /** 任务编码 */
    private String taskCode;

    /** 任务名称 */
    private String taskName;

    /** 版本 */
    private String version;

    /** 指导语 */
    private String guideText;

    /** 表现项选项 */
    private String resultOptions;

    /** 计分规则编码 */
    private String scoreRule;

    /** 权重 */
    private BigDecimal weight;

    /** 适用难度级别 */
    private String levelCode;

    /** 状态（0正常 1停用） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
