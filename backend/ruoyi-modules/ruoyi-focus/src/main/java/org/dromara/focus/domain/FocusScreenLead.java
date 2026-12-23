package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/** 机构筛查线索（表 focus_screen_lead，F14.7 / T37） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_screen_lead")
public class FocusScreenLead extends TenantEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id")
    private Long id;
    private String leadNo;
    private Long screenId;
    private String childName;
    private String guardianPhoneEnc;
    private String guardianPhoneHash;
    private String source;
    private Long ownerUserId;
    private String status;
    private Date lastFollowAt;
    private String closedReason;
    private Long convertedChildId;
    private String dataSource;
    @TableLogic
    private String delFlag;
}
