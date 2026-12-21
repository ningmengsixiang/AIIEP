package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;

/**
 * 个别化计划支持服务措施（表 focus_iep_service）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_iep_service")
public class FocusIepService extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 计划ID */
    private Long planId;

    /** 服务类型（1教育训练 2康复训练 3康复医疗 4辅助器具 5心理支持 6家庭支持 7其他） */
    private String serviceType;

    /** 服务名称 */
    private String serviceName;

    /** 频次说明 */
    private String freqDesc;

    /** 单次时长（分钟） */
    private Integer durationMin;

    /** 提供方 / 实施人 */
    private String provider;

    /** 场所 */
    private String place;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}