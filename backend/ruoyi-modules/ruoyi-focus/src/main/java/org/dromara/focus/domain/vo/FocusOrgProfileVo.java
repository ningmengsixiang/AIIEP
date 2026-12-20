package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 机构资料视图对象
 *
 * @author aiep-focus
 */
@Data
public class FocusOrgProfileVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantId;
    private String orgName;
    private String orgType;
    private String levelCode;
    private String licenseNo;
    private String agreementNo;
    private LocalDate agreementStart;
    private LocalDate agreementEnd;
    private String legalPerson;
    private String contactName;
    private String contactPhone;
    private String address;
    private String intro;
    private String initStatus;
    private Date initTime;
    private String initMsg;
}
