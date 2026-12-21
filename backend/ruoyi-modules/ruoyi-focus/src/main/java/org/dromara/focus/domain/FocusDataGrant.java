package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 跨机构只读授权（表 focus_data_grant，聚合根 DataGrant，F0.4 / AC-13 / T08）
 *
 * <p>该表登记在 {@code tenant.excludes}（无 tenant_id 列），不属于单一租户；
 * 全部查询必须显式带 {@code from_tenant_id} / {@code to_tenant_id} 条件（R17）。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_data_grant")
public class FocusDataGrant extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 授权编号（GR-YYMM-0001） */
    private String grantNo;

    /** 儿童ID（属于授权方租户） */
    private Long childId;

    /** 授权方租户编号（数据源租户） */
    private String fromTenantId;

    /** 接收方租户编号 */
    private String toTenantId;

    /** 范围位串（1 档案摘要 2 评估 4 计划 8 报告） */
    private Integer scopes;

    /** 开始时间 */
    private Date startTime;

    /** 到期时间 */
    private Date expireTime;

    /** 状态（1 有效 2 已撤销 3 已过期） */
    private String status;

    /** 授权原因 */
    private String reason;

    /** 撤销原因 */
    private String revokeReason;

    /** 撤销时间 */
    private Date revokeTime;

    @TableLogic
    private String delFlag;
}