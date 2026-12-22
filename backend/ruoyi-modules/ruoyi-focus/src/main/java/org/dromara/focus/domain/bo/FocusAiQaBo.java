package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 政策问答请求 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiQaBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String question;
}