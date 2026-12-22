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
 * 救助服务记录（表 focus_service_log，F9.2 / T23）。
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_service_log")
public class FocusServiceLog extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 救助记录ID */
    private Long rescueId;

    /** 儿童ID */
    private Long childId;

    /** 服务日期 */
    private LocalDate serviceDate;

    /** 服务项目（《残疾人基本康复服务目录（2025 年版）》） */
    private String serviceItem;

    /** 服务时长（分钟） */
    private Integer durationMin;

    /** 实施人用户ID */
    private Long implementerId;

    /** 监护人确认（0未确认 1已确认） */
    private String guardianConfirmed;

    /** 确认时间 */
    private Date confirmTime;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}