package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 儿童端待开始任务视图对象（GET /focus/child-api/tasks，SDD 儿童端接口）
 *
 * <p>T13 仅返回评估任务（taskType=assess）；训练任务字段由 T18/T19 接入后复用。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildTaskVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务类型（assess 评估 / train 训练，T13 仅 assess） */
    private String taskType;
    /** 任务ID（评估为评估ID） */
    private Long id;
    /** 儿童ID */
    private Long childId;
    /** 儿童姓名（仅任务上下文展示） */
    private String childName;
    /** 任务标题（基线评估 / 阶段评估 / 复评） */
    private String title;
    /** 评估类型（1基线 2阶段 3复评） */
    private String assessType;
    /** 评估状态（0待开始 1进行中） */
    private String status;
    /** 评估日期 */
    private LocalDate assessDate;
    /** 预计时长（分钟，儿童端任务卡估算展示） */
    private Integer minutes;
}
