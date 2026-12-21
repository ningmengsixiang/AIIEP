package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;

/**
 * 训练计划项（表 focus_training_plan，S4 / T17）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_training_plan")
public class FocusTrainingPlan extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 计划项编号（TP-yymm-0001） */
    private String planItemNo;

    /** 所属个别化计划ID */
    private Long planId;

    /** 所属计划版本 */
    private Integer planVersion;

    /** 关联目标ID（0 表示非目标类活动） */
    private Long goalId;

    /** 非目标类活动说明 */
    private String activityDesc;

    /** 儿童ID */
    private Long childId;

    /** 关卡ID */
    private Long levelId;

    /** 每周次数（1–14） */
    private Integer weeklyTimes;

    /** 单次时长（分钟） */
    private Integer minutes;

    /** 实施人 */
    private Long implementerId;

    /** 场所 */
    private String place;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 状态（1生效 2停用 3已作废） */
    private String status;

    /** 执行状态（0未开始 1进行中 2已完成） */
    private String execStatus;

    /** 目标变更待确认（0否 1是） */
    private String changeFlag;

    /** 备注 */
    private String remark;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
