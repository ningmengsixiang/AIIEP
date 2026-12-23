package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/** 筛查模型与阈值版本（表 focus_screen_model_version，F14.9 / T50） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_screen_model_version")
public class FocusScreenModelVersion extends TenantEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id")
    private Long id;
    private String versionNo;
    private String name;
    private LocalDate onlineDate;
    private Integer ageRangeMin;
    private Integer ageRangeMax;
    private String thresholdJson;
    private String modelDesc;
    private String status;
    private String isCurrent;
    private Long rollbackFromId;
    private Long publishedBy;
    private Date publishedAt;
    @TableLogic
    private String delFlag;
}
