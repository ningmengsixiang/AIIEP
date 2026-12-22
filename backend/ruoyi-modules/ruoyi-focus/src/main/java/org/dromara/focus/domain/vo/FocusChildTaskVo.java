package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 儿童端待开始任务视图对象（GET /focus/child-api/tasks，SDD 儿童端接口）。
 *
 * <p>T13 评估任务：taskType=assess，使用 assessType/status/assessDate 字段；
 * T18 训练任务：taskType=train，id 为训练计划项ID，使用 planItemId/goalDesc/levelCode 等字段。
 * 两类任务在同一儿童下合并展示，按评估优先、训练随后返回。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildTaskVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务类型（assess 评估 / train 训练） */
    private String taskType;
    /** 任务ID（评估为评估ID；训练为训练计划项ID） */
    private Long id;
    /** 训练计划项ID（训练任务等于 id，评估任务为空） */
    private Long planItemId;
    /** 儿童ID */
    private Long childId;
    /** 儿童姓名（仅任务上下文展示） */
    private String childName;
    /** 任务标题（评估：基线/阶段/复评；训练：关卡名称） */
    private String title;
    /** 评估类型（1基线 2阶段 3复评） */
    private String assessType;
    /** 评估状态（0待开始 1进行中） */
    private String status;
    /** 评估日期 */
    private LocalDate assessDate;
    /** 预计时长（分钟） */
    private Integer minutes;
    /** 训练目标说明（非目标类活动为空） */
    private String goalDesc;
    /** 非目标类活动说明 */
    private String activityDesc;
    /** 关卡编码 */
    private String levelCode;
    /** 关卡名称 */
    private String levelName;
}