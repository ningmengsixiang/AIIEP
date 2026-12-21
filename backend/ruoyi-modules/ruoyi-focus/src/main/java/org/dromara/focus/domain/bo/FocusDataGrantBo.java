package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 跨机构授权列表查询入参（GET /focus/data-grant/list 与 /received）
 *
 * @author aiep-focus
 */
@Data
public class FocusDataGrantBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 授权编号（模糊） */
    private String grantNo;

    /** 儿童ID */
    private Long childId;

    /** 儿童姓名（模糊，仅授权方本租户儿童） */
    private String childName;

    /** 状态（1 有效 2 已撤销 3 已过期；仅 /list 使用，/received 恒为有效） */
    private String status;

    /** 接收方租户编号 */
    private String toTenantId;

    /** 授权方租户编号 */
    private String fromTenantId;
}