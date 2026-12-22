package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 训练场次视图对象（F6.1 / F6.3 / T18）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 场次业务唯一ID */
    private String sessionId;
    /** 儿童ID */
    private Long childId;
    private String childNo;
    private String childName;
    /** 计划ID / 编号 */
    private Long planId;
    private String planNo;
    /** 训练计划项ID / 编号 */
    private Long planItemId;
    private String planItemNo;
    /** 目标ID / 目标描述 */
    private Long goalId;
    private String goalDesc;
    /** 非目标类活动说明 */
    private String activityDesc;
    /** 关卡ID / 编码 / 名称 */
    private Long levelId;
    private String levelCode;
    private String levelName;
    /** 开始 / 结束时间 */
    private Date startTime;
    private Date endTime;
    /** 时长（秒） */
    private Integer durationSec;
    /** 状态（0进行中 1完成 2中止） */
    private String status;
    /** 采集指标 */
    private java.util.Map<String, Object> metrics;
    /** 来源（1设备采集 2治疗师旁记） */
    private String source;
    /** 操作人 */
    private Long operatorId;
    private String operatorName;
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
    /** 创建 / 更新时间 */
    private Date createTime;
    private Date updateTime;
    /** 更正申请留痕（详情接口返回，按时间升序） */
    private java.util.List<FocusSessionCorrectionVo> corrections;
}