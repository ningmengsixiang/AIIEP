package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 结算月度汇总 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusServiceSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String period;
    private Integer serviceCount;
    private Integer totalMinutes;
    private Integer confirmedCount;
    private Integer unconfirmedCount;
}