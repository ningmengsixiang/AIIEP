package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 月度救助结算单（表 focus_settlement，F9.3 / T23）。
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_settlement")
public class FocusSettlement extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 结算编号（ST-yymm-0001） */
    private String settlementNo;

    /** 救助记录ID */
    private Long rescueId;

    /** 儿童ID */
    private Long childId;

    /** 结算周期 YYYYMM */
    private String period;

    /** 服务次数 */
    private Integer serviceCount;

    /** 服务总分钟数 */
    private Integer totalMinutes;

    /** 结算金额 */
    private BigDecimal amount;

    /** 状态（0待确认 1已确认 2已作废） */
    private String status;

    /** 确认时间 */
    private Date confirmTime;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}