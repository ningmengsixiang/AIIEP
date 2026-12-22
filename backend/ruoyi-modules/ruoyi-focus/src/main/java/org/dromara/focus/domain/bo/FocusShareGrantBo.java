package org.dromara.focus.domain.bo;

import lombok.Data;
/** 共享授权查询条件 */
@Data
public class FocusShareGrantBo {
    private String grantNo;
    private Long childId;
    private String direction;
    private String status;
    private String toTenantId;
    private String expiring;
}
