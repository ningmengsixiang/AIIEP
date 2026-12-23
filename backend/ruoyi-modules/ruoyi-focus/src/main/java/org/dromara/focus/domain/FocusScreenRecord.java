package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/** 早期筛查记录（表 focus_screen_record，F14.1–F14.8 / T35/T36） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_screen_record")
public class FocusScreenRecord extends TenantEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id")
    private Long id;
    private String screenNo;
    private Long childId;
    private String tempChildNameEnc;
    private String tempGuardianPhoneEnc;
    private String tempGuardianPhoneHash;
    private LocalDate birthDate;
    private Long guardianUserId;
    private Long consentId;
    private String guardianConsentSnapshotJson;
    private String status;
    private Integer uploadDurationSec;
    private Long modelVersionId;
    private String resultLevel;
    private String dimScoresJson;
    private String clipsJson;
    private String nextSteps;
    private Date analysisStartedAt;
    private Date analysisFinishedAt;
    private String failReason;
    private Integer retryCount;
    private Date videoDeletedAt;
    private String videoDeleteReason;
    private String dataSource;
    private String analysisTaskId;
    private String videoQualityJson;
    @TableLogic
    private String delFlag;
}
