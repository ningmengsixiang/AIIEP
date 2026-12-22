package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 配置状态 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiConfigVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean enabled;
    private String configKey;
    private String notice;
    private String qaNotice;
    private String modelVersion;
    private String kbVersion;
    private List<String> scenes = new ArrayList<>(List.of("plan", "report", "qa"));
}