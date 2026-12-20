package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 评估维度（表 focus_dimension）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_dimension")
public class FocusDimension extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 维度编码 */
    private String dimensionCode;

    /** 维度名称 */
    private String dimensionName;

    /** 排序 */
    private Integer sortOrder;

    /** 维度说明 */
    private String description;

    /** 状态（0正常 1停用） */
    private String status;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
