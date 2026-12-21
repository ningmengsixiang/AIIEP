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
 * 个别化计划聚合根（表 focus_iep_plan，IEP / IRP / 送教上门教育康复方案）
 *
 * <p>状态：0 草稿 / 1 待审议 / 2 待签字 / 3 已生效 / 4 执行中 / 5 待复评 / 6 已结案 / 7 已修订。
 * 版本链由 parent_plan_id + version_no + is_current 表达，不提供物理删除。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_iep_plan")
public class FocusIepPlan extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 计划编号（IEP-26-0001 / IRP-26-0001 / SJ-26-0001） */
    private String planNo;

    /** 儿童ID */
    private Long childId;

    /** 计划类型（1 IEP / 2 IRP / 3 送教上门教育康复方案） */
    private String planType;

    /** 版本号（同链从 1 递增） */
    private Integer versionNo;

    /** 上一版本计划ID（首版为空） */
    private Long parentPlanId;

    /** 是否当前版本（1是 0否） */
    private String isCurrent;

    /** 周期开始日期 */
    private LocalDate cycleStart;

    /** 周期结束日期 */
    private LocalDate cycleEnd;

    /** 状态（0草稿 1待审议 2待签字 3已生效 4执行中 5待复评 6已结案 7已修订） */
    private String status;

    /** 引用评估ID（必须为已完成复核的评估） */
    private Long sourceAssessmentId;

    /** 现状与需求摘要 / 实施安排 */
    private String summary;

    /** 修订原因 */
    private String reviseReason;

    /** 审核退回原因 */
    private String rejectReason;

    /** 生效时间 */
    private Date effectiveAt;

    /** 下次评量日期 */
    private LocalDate nextReviewDate;

    /** 签字记录 JSON（监护人签字 + 机构签发） */
    private String signRecordJson;

    /** 结案总结 */
    private String closeSummary;

    /** 结案时间 */
    private Date closeTime;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}