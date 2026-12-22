package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 政策问答结果 VO（T23 / F13.3）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiQaVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long logId;
    private String scene = "3";
    private String sceneLabel = "政策问答";
    private Boolean aiFlag = Boolean.TRUE;
    private String notice;
    private String modelVersion;
    private String inputDigest;
    private String question;
    private Boolean grounded;
    private String answer;
    private List<Citation> citations = new ArrayList<>();

    @Data
    public static class Citation implements Serializable {
        private static final long serialVersionUID = 1L;
        private String title;
        private String clause;
        private String excerpt;
    }
}