package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 目标库（表 focus_goal_library）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_goal_library")
public class FocusGoalLibrary extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 维度编码 */
    private String dimensionCode;

    /** 年龄段 */
    private String ageRange;

    /** 难度（1 L1 2 L2 3 L3） */
    private String difficulty;

    /** 目标描述 */
    private String goalDesc;

    /** 基线提示 */
    private String baselineHint;

    /** 目标提示 */
    private String targetHint;

    /** 测量方法 */
    private String measureMethod;

    /** 测量频次 */
    private String measureFreq;

    /** 状态（0正常 1停用） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
