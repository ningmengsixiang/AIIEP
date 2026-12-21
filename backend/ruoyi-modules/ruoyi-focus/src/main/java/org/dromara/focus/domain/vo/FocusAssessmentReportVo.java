package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 评估报告数据（GET /focus/assessment/{id}/report，F3.7 / V08）。
 *
 * <p>儿童姓名脱敏输出；雷达与维度得分来自已锁定评估的 {@code dim_scores_json}，
 * 优势 / 关注项优先取评估记录中的中性措辞，否则按维度得分相对水平生成中性表述；
 * 固定带数据来源标识与合规声明，仅已完成（status=3）评估可查询。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentReportVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long assessmentId;
    private String assessmentNo;
    private String assessType;
    private LocalDate assessDate;
    private String frameworkVersion;
    private String status;

    private Long childId;
    private String childNo;
    /** 儿童姓名（脱敏：保留首字） */
    private String childNameMask;
    private String childGender;
    private String childBirthDate;

    private String assessorName;
    private String reviewerName;
    private Date reviewTime;
    private String reviewComment;
    private Date submitTime;

    private Long thresholdVersionId;
    private String thresholdVersionCode;
    private String thresholdVersionName;
    /** 阈值是否已校准（0 未校准 / 1 已校准） */
    private String thresholdCalibrated;
    private BigDecimal totalScore;
    /** 表现分布标签（未校准也仅展示分布，不给分级） */
    private String distributionLabel;
    /** 分级标签（仅已校准且已完成复核时输出） */
    private String gradeLabel;

    /** 优势项（中性措辞） */
    private String strengths;
    /** 关注项（中性措辞） */
    private String concerns;
    /** 专业观察补充（原始记录字段） */
    private String observationNote;

    private String dataSource;
    private String dataSourceLabel;
    /** 报告中出现的数据来源图例 */
    private List<String> dataSourceLegend = new ArrayList<>();

    /** 雷达图 / 维度得分表数据（按配置顺序） */
    private List<FocusAssessmentReportDimensionVo> dimensions = new ArrayList<>();
    /** 与自动计分分开展示的专业观察记录（来自明细备注） */
    private List<FocusAssessmentObservationVo> observations = new ArrayList<>();

    /** 固定合规声明 */
    private String disclaimer;
    private Date generatedAt;
}
