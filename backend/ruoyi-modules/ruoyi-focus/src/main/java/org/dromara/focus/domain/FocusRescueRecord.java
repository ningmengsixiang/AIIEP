package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;

/**
 * 救助对象（表 focus_rescue_record，F9.1 / T23）。
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_rescue_record")
public class FocusRescueRecord extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 救助编号（RS-yymm-0001） */
    private String rescueNo;

    /** 儿童ID */
    private Long childId;

    /** 救助申请编号 */
    private String applyNo;

    /** 状态（0待申请 1审核中 2已备案 3服务中 4待结算 5已结算 6已到期 7已作废） */
    private String status;

    /** 救助类型（1 0-6集中 2 7+机构+社区+家庭 3 7+集中 4视力） */
    private String rescueType;

    /** 残疾类别（字典 focus_disability_type） */
    private String disabilityType;

    /** 残疾等级（1-4） */
    private String disabilityLevel;

    /** 救助周期开始 */
    private LocalDate startDate;

    /** 救助周期结束 */
    private LocalDate endDate;

    /** 协议编号 */
    private String agreementNo;

    /** 协议开始 */
    private LocalDate agreementStart;

    /** 协议结束 */
    private LocalDate agreementEnd;

    /** 备案回执号 */
    private String filingNo;

    /** 标准ID */
    private Long standardId;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}