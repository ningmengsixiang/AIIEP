package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 月度结算生成 / 查询 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSettlementBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long rescueId;
    private Long childId;
    private String rescueNo;
    private String childName;
    private String period;
    private String status;
    private BigDecimal amount;
    private String remark;
}