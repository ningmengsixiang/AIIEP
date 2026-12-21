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
 * 评估聚合根（表 focus_assessment，F3.1–F3.8）
 *
 * <p>状态：0 待开始 / 1 进行中 / 2 待复核 / 3 已完成 / 4 已作废。
 * 作废为软删除（status=4 且 del_flag=1），历史评估仅供已完成且已复核（status=3）被计划引用。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_assessment")
public class FocusAssessment extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 评估编号（AS-YYMM-0001） */
    private String assessmentNo;

    /** 儿童ID */
    private Long childId;

    /** 类型（1基线 2阶段 3复评） */
    private String assessType;

    /** 评估日期 */
    private LocalDate assessDate;

    /** 评估人ID */
    private Long assessorId;

    /** 状态（0待开始 1进行中 2待复核 3已完成 4已作废） */
    private String status;

    /** 阈值版本ID */
    private Long thresholdVersionId;

    /** 框架版本 */
    private String frameworkVersion;

    /** 维度得分 JSON（{dimCode:score}） */
    private String dimScoresJson;

    /** 总分 */
    private BigDecimal totalScore;

    /** 优势 */
    private String strengths;

    /** 关注点 */
    private String concerns;

    /** 观察记录 */
    private String observationNote;

    /** 复核人ID */
    private Long reviewerId;

    /** 复核意见 */
    private String reviewComment;

    /** 复核时间 */
    private Date reviewTime;

    /** 来源（1设备采集 2专业观察 3模拟数据） */
    private String dataSource;

    /** 开始时间 */
    private Date startTime;

    /** 提交时间 */
    private Date submitTime;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}
