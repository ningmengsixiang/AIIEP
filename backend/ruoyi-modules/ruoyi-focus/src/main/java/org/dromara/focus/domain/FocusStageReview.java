package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 阶段评量主表（表 focus_stage_review，F4.8 / UC-17）
 *
 * <p>同计划 + 版本仅允许 1 份非作废评量；状态机：待评 0 →提交→ 待复核 1 →复核通过→ 已确认 2；
 * 待评 / 待复核可作废为 3；复核退回回到 0。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_stage_review")
public class FocusStageReview extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 评量编号（SM-yymm-0001） */
    private String reviewNo;

    /** 计划ID */
    private Long planId;

    /** 计划版本快照 */
    private Integer planVersion;

    /** 儿童ID */
    private Long childId;

    /** 评量日期 */
    private LocalDate reviewDate;

    /** 评量人用户ID（到期自动生成时为空） */
    private Long reviewerId;

    /** 状态（0待评 1待复核 2已确认 3已作废） */
    private String status;

    /** 达成率参考值（%，2 位小数；复核通过时计算） */
    private BigDecimal overallRate;

    /** 评量整体说明 / 提交说明 */
    private String comment;

    /** 复核人用户ID */
    private Long auditorId;

    /** 复核时间 */
    private Date auditTime;

    /** 复核意见 */
    private String auditComment;

    /** 备注（作废原因等，最大 200 字） */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}