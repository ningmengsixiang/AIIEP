package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 评估表现项明细（表 focus_assessment_item，F3.3 / F3.4）
 *
 * <p>同一评估下 item_key 唯一，保存时同 key 覆盖；result_level：1 独立完成 / 2 提示下完成 /
 * 3 未能完成 / 4 未评估；prompt_level：0 无提示 / 1 语言 / 2 手势 / 3 肢体辅助。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_assessment_item")
public class FocusAssessmentItem extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 评估ID */
    private Long assessmentId;

    /** 维度编码 */
    private String dimensionCode;

    /** 评估任务ID */
    private Long taskId;

    /** 任务版本快照 */
    private String taskVersion;

    /** 表现项键（评估内唯一） */
    private String itemKey;

    /** 表现项名称 */
    private String itemName;

    /** 结果等级（1独立完成 2提示下完成 3未能完成 4未评估） */
    private String resultLevel;

    /** 提示等级（0无提示 1语言提示 2手势提示 3肢体辅助） */
    private String promptLevel;

    /** 反应时（毫秒） */
    private Integer reactionMs;

    /** 轮次 */
    private Integer rounds;

    /** 单项参考得分（任务权重 × 结果系数） */
    private BigDecimal score;

    /** 来源（1设备采集 2专业观察） */
    private String dataSource;

    /** 记录人ID */
    private Long recorderId;

    /** 记录时间 */
    private Date recordTime;

    /** 备注 */
    private String remark;
}
