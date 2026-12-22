package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 救助对象保存 / 查询 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusRescueRecordBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long childId;
    private String childName;
    private String rescueNo;
    private String applyNo;
    private String status;
    private String rescueType;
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
}