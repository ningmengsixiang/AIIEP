package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 儿童端评估已有记录视图对象（只保留继续执行所需字段）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildAssessRecordVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 明细ID */
    private Long id;
    /** 评估任务ID */
    private Long taskId;
    /** 表现项键（儿童端固定为 child:{taskId}） */
    private String itemKey;
    /** 表现项名称 */
    private String itemName;
    /** 结果等级（1独立完成 2提示下完成 3未能完成 4未评估） */
    private String resultLevel;
    /** 提示等级（0无提示 1语言 2手势 3肢体辅助） */
    private String promptLevel;
    /** 反应时（毫秒） */
    private Integer reactionMs;
    /** 轮次 */
    private Integer rounds;
    /** 单项得分 */
    private BigDecimal score;
    /** 记录人ID */
    private Long recorderId;
    /** 记录时间 */
    private Date recordTime;
    /** 备注 */
    private String remark;
}
