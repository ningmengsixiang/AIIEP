package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 阈值版本（表 focus_threshold_version）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_threshold_version")
public class FocusThresholdVersion extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 版本编码 */
    private String versionCode;

    /** 版本名称 */
    private String versionName;

    /** 是否已校准（0未校准 1已校准） */
    private String calibrated;

    /** 权重、分档、阈值 JSON */
    private String rulesJson;

    /** 状态（0正常 1停用） */
    private String status;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
