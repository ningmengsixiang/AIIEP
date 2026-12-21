package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;

/**
 * 个别化计划目标（表 focus_iep_goal，长期 / 短期目标）
 *
 * <p>短期目标须满足 R07 六项量化字段：基线值、目标值、测量方式、评量频次、责任人、起止日期。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_iep_goal")
public class FocusIepGoal extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 计划ID */
    private Long planId;

    /** 目标编号（计划内 G-001 递增） */
    private String goalNo;

    /** 类型（1长期 2短期） */
    private String goalType;

    /** 关联维度编码 */
    private String dimensionCode;

    /** 目标描述 */
    private String goalDesc;

    /** 基线值（短期必填） */
    private String baselineValue;

    /** 目标值（短期必填） */
    private String targetValue;

    /** 测量方式（1观察量表 2次数记录 3测试 4其他） */
    private String measureMethod;

    /** 评量频次（短期必填） */
    private String measureFreq;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 责任人用户ID */
    private Long ownerUserId;

    /** 状态（1未开始 2进行中 3已达成 4未达成 5已调整 6已取消） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}