package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 远程督导预约（表 focus_supervision_appointment，F17.4 / T32）。
 *
 * <p>状态：0 待确认 / 1 已确认 / 2 已完成 / 3 已取消；方式：1 电话 / 2 到店 / 3 线上会议。仅异步预约，不做实时视频问诊。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_supervision_appointment")
public class FocusSupervisionAppointment extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    private Long guardianId;

    private Long childId;

    /** 期望时段 JSON 数组 */
    private String preferSlotsJson;

    private String questionDesc;

    /** 状态（0待确认 1已确认 2已完成 3已取消） */
    private String status;

    private Date confirmTime;

    /** 方式（1电话 2到店 3线上） */
    private String way;

    private Long therapistId;

    private String cancelReason;

    @TableLogic
    private String delFlag;
}
