package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class FocusDataAccessLogVo {
    private Long id;
    private Long grantId;
    private Long childId;
    private String toTenantId;
    private Long userId;
    private String userName;
    private String scopeKey;
    private Date accessTime;
    private String accessDesc;
}
