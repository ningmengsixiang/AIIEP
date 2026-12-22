package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/** 评估复用引用（表 focus_eval_reference，平台级 tenant=000000，tenant.excludes；状态 1有效 2已失效） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_eval_reference")
public class FocusEvalReference extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id") private Long id;
    private String tenantId;
    private String refNo;
    private Long grantId;
    private String sourceTenantId;
    private String toTenantId;
    private Long sourceAssessmentId;
    private String sourceAssessmentNo;
    private Date sourceDate;
    private String sourceScoresJson;
    private Long referencedBy;
    private Date referencedAt;
    private String purpose;
    private String isReassessment;
    private Long newAssessmentId;
    private String status;
    @TableLogic private String delFlag;
}
