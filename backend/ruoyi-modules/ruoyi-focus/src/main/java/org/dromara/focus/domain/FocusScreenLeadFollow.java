package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/** 筛查线索跟进记录（表 focus_screen_lead_follow，只追加 / T37） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_screen_lead_follow")
public class FocusScreenLeadFollow extends TenantEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id")
    private Long id;
    private Long leadId;
    private String fromStatus;
    private String toStatus;
    private String note;
    private Long operatorId;
}
