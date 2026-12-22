package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 报告解读结果 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiReportSuggestVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long logId;
    private String scene = "2";
    private String sceneLabel = "报告解读";
    private Boolean aiFlag = Boolean.TRUE;
    private String notice;
    private String modelVersion;
    private String inputDigest;
    private Long reportId;
    private String reportNo;
    private Long childId;
    private String childName;
    private String interpretation;
    private List<String> suggestions = new ArrayList<>();
    private List<String> cautions = new ArrayList<>();
    private String disclaimer;
}