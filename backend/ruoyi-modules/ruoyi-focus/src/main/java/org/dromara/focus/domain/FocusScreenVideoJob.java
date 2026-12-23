package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/** 筛查视频存储任务（表 focus_screen_video_job，F14.2 / F14.8 / T35/T36） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_screen_video_job")
public class FocusScreenVideoJob extends TenantEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id")
    private Long id;
    private String jobId;
    private Long screenId;
    private String bucket;
    private String objectKeyEnc;
    private Long fileSize;
    private Integer durationSec;
    private String uploadStatus;
    private String storeStatus;
    private Integer retentionDaysSnapshot;
    private Date expireAt;
    private String deleteReason;
    private Date deletedAt;
    private Long deleteAuditId;
}
