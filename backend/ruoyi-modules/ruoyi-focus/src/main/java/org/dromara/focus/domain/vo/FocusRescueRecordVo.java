package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 救助对象 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusRescueRecordVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String rescueNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String applyNo;
    private String status;
    private String statusLabel;
    private String rescueType;
    private String rescueTypeLabel;
    private String disabilityType;
    private String disabilityLevel;
    private LocalDate startDate;
    private LocalDate endDate;
    private String agreementNo;
    private LocalDate agreementStart;
    private LocalDate agreementEnd;
    private String filingNo;
    private Long standardId;
    private String remark;
    /** 距离救助周期结束剩余天数（负数表示已到期） */
    private Long daysToExpiry;
    /** 是否进入到期提醒窗口 */
    private Boolean expiring;
    /** 有效期状态：normal / warning / expired / none */
    private String expiryState;
    private Date createTime;
    private Date updateTime;
}