package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 使用记录查询 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiLogBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String scene;
    private String adopted;
    private String keyword;
    private String from;
    private String to;
}