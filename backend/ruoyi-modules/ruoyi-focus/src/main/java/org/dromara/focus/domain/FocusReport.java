package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/**
 * 阶段报告聚合根（表 focus_report，F8.1 / F8.2 / T21）。
 *
 * <p>状态机：0 草稿 → 1 待审核 → 2 已签发；已签发 → 3 已作废。签发后 snapshot_json 不可变（R06），
 * 更正须以 origin_report_id 生成新报告（编号追加 -C1 / -C2 …）。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_report")
public class FocusReport extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 报告编号（RP-yymm-0001，更正版 RP-yymm-0001-C1） */
    private String reportNo;

    /** 儿童ID */
    private Long childId;

    /** 报告类型（1 阶段 2 结案 3 评估 4 家长版） */
    private String reportType;

    /** 计划ID */
    private Long planId;

    /** 计划版本号 */
    private Integer planVersion;

    /** 纳入报告快照的评估ID（逗号分隔） */
    private String assessmentIds;

    /** 阶段评量ID */
    private Long reviewId;

    /** 报告周期开始 */
    private LocalDate periodStart;

    /** 报告周期结束 */
    private LocalDate periodEnd;

    /** 状态（0 草稿 1 待审核 2 已签发 3 已作废） */
    private String status;

    /** 快照 JSON（雷达、目标达成、训练统计、趋势、建议、合规声明） */
    private String snapshotJson;

    /** 建议（模板可编辑） */
    private String suggestions;

    /** AI 生成标识（0 否 1 是） */
    private String aiFlag;

    /** 签发人ID */
    private Long signedBy;

    /** 签发时间 */
    private Date signedAt;

    /** 作废原因 */
    private String invalidReason;

    /** 原报告ID（更正链指向根报告） */
    private Long originReportId;

    /** 导出次数 */
    private Integer exportCount;

    /** 备注 */
    private String remark;

    /** 家长在线签字记录 JSON（T34） */
    private String parentSignJson;

    /** 删除标记 */
    @TableLogic
    private String delFlag;
}