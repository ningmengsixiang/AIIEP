package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;
import java.util.List;

/** 远程督导预约 VO */
@Data
public class FocusSupervisionAppointmentVo {
    private Long id;
    private Long guardianId;
    private Long childId;
    private String childName;
    private String childNameMask;
    private List<String> preferSlots;
    private String questionDesc;
    /** 0 待确认 / 1 已确认 / 2 已完成 / 3 已取消 */
    private String status;
    private String statusLabel;
    private Date confirmTime;
    private String way;
    private String wayLabel;
    private Long therapistId;
    private String therapistName;
    private String cancelReason;
    private Date createTime;
    private Date updateTime;
    /** 预约关联展示任务（当前儿童最近一条可关联任务） */
    private String taskNo;
    private String taskTitle;
}
