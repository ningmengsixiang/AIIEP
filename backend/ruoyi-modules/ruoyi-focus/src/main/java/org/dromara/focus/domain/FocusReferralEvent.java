package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 转介闭环事件（表 focus_referral_event，只追加；无 update_by / update_time 列，不继承 BaseEntity）。
 *
 * @author aiep-focus
 */
@Data
@TableName("focus_referral_event")
public class FocusReferralEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;
    private String tenantId;
    private Long referralId;
    /** draft/submit/confirm/reject/accept/start/complete/close/expire/withdraw/resend */
    private String action;
    private Long operatorId;
    private String note;
    @TableLogic
    private String delFlag;
    private Long createDept;
    private Long createBy;
    private Date createTime;
}
