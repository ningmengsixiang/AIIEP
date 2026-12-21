package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 转介与安置（表 focus_referral，聚合根 Referral，F2.4 / T08）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_referral")
public class FocusReferral extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 转介编号（RF-YYMM-0001） */
    private String referralNo;

    /** 儿童ID */
    private Long childId;

    /** 方向（1 转入 / 2 转出） */
    private String direction;

    /** 来源机构 */
    private String fromOrg;

    /** 去向机构 */
    private String toOrg;

    /** 安置方式（1 随班就读 2 特教学校 3 送教上门 4 康复机构 5 其他） */
    private String placementType;

    /** 转介原因 */
    private String reason;

    /** 转介材料清单（JSON 数组） */
    private String materialsJson;

    /** 转介时间 */
    private Date referralTime;

    /** 状态（1 已登记 2 已完成 3 已取消） */
    private String status;

    /** 关联跨机构授权ID（可选） */
    private Long grantId;

    @TableLogic
    private String delFlag;
}