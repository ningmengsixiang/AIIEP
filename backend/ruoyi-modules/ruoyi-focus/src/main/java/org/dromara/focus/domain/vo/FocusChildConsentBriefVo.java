package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 儿童详情内的知情同意摘要（focus_consent_record 只读快照，T07 落地前由 JdbcTemplate 查询）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildConsentBriefVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String consentNo;
    private String consentType;
    private Integer scope;
    private Date signTime;
    private LocalDate expireDate;
    private String status;
}
