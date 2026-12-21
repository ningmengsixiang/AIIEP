package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 阶段评量项（表 focus_stage_review_item，F4.8 / R09）
 *
 * <p>评量项只来自创建时的短期目标快照，不可增删；achieve_level 无默认值，由人工逐条选择。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_stage_review_item")
public class FocusStageReviewItem extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 评量ID */
    private Long reviewId;

    /** 目标ID */
    private Long goalId;

    /** 目标描述快照 */
    private String goalDesc;

    /** 达成程度（1达成 2部分达成 3未达成 4不再适用；无默认值） */
    private String achieveLevel;

    /** 评量依据 */
    private String basis;

    /** 调整建议 */
    private String suggestion;

    /** 训练参考数据快照 JSON */
    private String dataSnapshotJson;

    /** 排序 */
    private Integer sortOrder;
}