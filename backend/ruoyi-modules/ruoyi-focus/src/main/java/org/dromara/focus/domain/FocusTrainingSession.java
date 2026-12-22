package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 训练场次（表 focus_training_session，S4 / T18 / TrainingSession 聚合）。
 *
 * <p>业务唯一键 {@code (tenant_id, session_id)}；状态 0 进行中 / 1 完成 / 2 中止；
 * 完成或中止后核心指标不可改，更正申请以审计留痕记录，不覆盖原始场次。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_training_session")
public class FocusTrainingSession extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 场次业务唯一ID（客户端生成 UUID，租户内唯一） */
    private String sessionId;

    /** 儿童ID */
    private Long childId;

    /** 所属个别化计划ID */
    private Long planId;

    /** 训练计划项ID */
    private Long planItemId;

    /** 关联目标ID（非目标类活动为空） */
    private Long goalId;

    /** 关卡ID */
    private Long levelId;

    /** 开始时间 */
    private Date startTime;

    /** 结束时间 */
    private Date endTime;

    /** 场次时长（秒，受机构时长上限约束） */
    private Integer durationSec;

    /** 状态（0进行中 1完成 2中止） */
    private String status;

    /** 采集指标 JSON */
    private String metricsJson;

    /** 来源（1设备采集 2治疗师旁记） */
    private String source;

    /** 操作人用户ID */
    private Long operatorId;

    /** 设备标识 */
    private String deviceId;

    /** 离线补传标记（0否 1是） */
    private String offlineFlag;

    /** 中止原因 */
    private String abortReason;

    /** 是否超时长上限（0否 1是） */
    private String durationExceeded;

    /** 数据来源（1设备采集 2专业观察 3模拟数据） */
    private String dataSource;

    /** 备注 */
    private String remark;
}