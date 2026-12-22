package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 月度结算单 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSettlementVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String settlementNo;
    private Long rescueId;
    private String rescueNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String period;
    private Integer serviceCount;
    private Integer totalMinutes;
    private BigDecimal amount;
    private String status;
    private String statusLabel;
    private Integer unconfirmedCount;
    private Date confirmTime;
    private String remark;
    private Date createTime;
}