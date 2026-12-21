package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 跨机构只读授权列表出参（/list 授权方发出；/received 接收方收到）
 *
 * @author aiep-focus
 */
@Data
public class FocusDataGrantVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String grantNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String fromTenantId;
    private String fromTenantName;
    private String toTenantId;
    private String toTenantName;
    /** 范围位串 */
    private Integer scopes;
    /** 范围位列表（1 / 2 / 4 / 8） */
    private List<Integer> scopeBits;
    /** 范围中文标签 */
    private List<String> scopeLabels;
    private Date startTime;
    private Date expireTime;
    /** 展示状态：1 有效 2 已撤销 3 已过期（valid 且已过到期时间的按 3 展示，与读取判定一致） */
    private String status;
    private String reason;
    private String revokeReason;
    private Date revokeTime;
    private Date createTime;
}