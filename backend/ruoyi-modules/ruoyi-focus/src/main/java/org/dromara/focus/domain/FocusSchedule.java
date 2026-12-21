package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/**
 * 排课与考勤（表 focus_schedule，S4 / T17）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_schedule")
public class FocusSchedule extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 儿童ID */
    private Long childId;

    /** 训练计划项ID */
    private Long planItemId;

    /** 排课日期 */
    private LocalDate planDate;

    /** 开始时间 HH:mm */
    private String startTime;

    /** 结束时间 HH:mm */
    private String endTime;

    /** 实施人用户ID */
    private Long implementerId;

    /** 地点 */
    private String place;

    /** 考勤（0未到 1到场 2迟到 3请假 4缺勤） */
    private String attendance;

    /** 点名时间 */
    private Date checkTime;

    /** 关联训练场次ID */
    private String sessionId;

    /** 备注 */
    private String remark;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
