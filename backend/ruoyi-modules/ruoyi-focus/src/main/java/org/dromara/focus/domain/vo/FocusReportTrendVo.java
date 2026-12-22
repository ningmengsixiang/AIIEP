package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 历史报告趋势 VO（T22 / F8.5 数据基础）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long childId;
    private String childNo;
    private String childName;
    /** 已签发报告数量 */
    private Integer reportCount;
    /** 维度编码顺序 */
    private List<String> dimensionCodes = new ArrayList<>();
    /** 维度编码 -> 维度名称 */
    private Map<String, String> dimensionNames = new LinkedHashMap<>();
    /** 按报告周期升序排列的趋势点（仅 status=2 已签发报告） */
    private List<FocusReportTrendPointVo> points = new ArrayList<>();
    /** 已确认阶段评量但尚未生成已签发报告的缺失项（F8.5 标注「未生成」） */
    private List<MissingReport> missingReports = new ArrayList<>();

    @Data
    public static class MissingReport implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long reviewId;
        private String reviewNo;
        private LocalDate reviewDate;
        private Long planId;
        private String planNo;
        private Integer planVersion;
        private String status = "missing";
        private String statusLabel = "未生成";
        private String hint = "已确认阶段评量尚未生成已签发报告";
    }
}