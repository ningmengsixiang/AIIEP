package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 儿童端评估任务详情视图对象（GET /focus/child-api/assess/{id}，F3.11）
 *
 * <p>只输出当前任务所需的任务卡、指导语与已有记录，不含得分、分级与档案信息（R18）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildAssessDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评估ID */
    private Long id;
    /** 评估编号 */
    private String assessmentNo;
    /** 儿童ID */
    private Long childId;
    /** 儿童姓名（仅用于二次确认与任务上下文） */
    private String childName;
    /** 评估类型（1基线 2阶段 3复评） */
    private String assessType;
    /** 任务标题 */
    private String title;
    /** 评估状态（0待开始 1进行中） */
    private String status;
    /** 评估日期 */
    private LocalDate assessDate;
    /** 预计时长（分钟） */
    private Integer minutes;
    /** 当前生效任务总数 */
    private Integer totalTasks;
    /** 已有记录的生效任务数 */
    private Integer recordedTasks;
    /** 任务卡（按配置顺序） */
    private List<FocusChildTaskItemVo> tasks = new ArrayList<>();
    /** 已有记录（含管理端录入与儿童端录入） */
    private List<FocusChildAssessRecordVo> records = new ArrayList<>();
}
