package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * AI 使用记录 VO（T23 / F13.4）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiLogVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String userName;
    private String scene;
    private String sceneLabel;
    private String inputDigest;
    private String outputJson;
    private String modelVersion;
    private String adopted;
    private Date adoptedTime;
    private Date createTime;
}