package org.dromara.focus.domain.vo;

import cn.hutool.json.JSONObject;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 阶段报告视图对象（F8.1 / F8.2 / T21）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String reportNo;
    private Long childId;
    private String childNo;
    private String childName;
    /** 1 阶段 2 结案 3 评估 4 家长版 */
    private String reportType;
    private Long planId;
    private String planNo;
    private Integer planVersion;
    /** 引用评估ID列表（逗号分隔） */
    private String assessmentIds;
    private Long reviewId;
    private String reviewNo;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    /** 0 草稿 1 待审核 2 已签发 3 已作废 */
    private String status;
    /** 建议（模板可编辑） */
    private String suggestions;
    private String aiFlag;
    private Long signedBy;
    private String signedByName;
    private Date signedAt;
    private String invalidReason;
    private Long originReportId;
    private String originReportNo;
    private Integer exportCount;
    private String remark;
    private Date createTime;
    private Date updateTime;
    /** 报告快照（仅详情返回） */
    private JSONObject snapshot;
    /** 趋势摘要（提高 / 持平 / 下降，列表可选展示） */
    private String trend;
    private BigDecimal baseAvgRatio;
    private BigDecimal currentAvgRatio;
}