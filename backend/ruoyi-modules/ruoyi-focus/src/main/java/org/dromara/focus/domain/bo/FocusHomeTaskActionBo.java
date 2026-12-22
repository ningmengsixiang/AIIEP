package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家庭任务动作（关闭 / 督导确认 / 完成 / 取消） */
@Data
public class FocusHomeTaskActionBo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 关闭原因 / 取消原因（取消必填） */
    @Size(max = 500, message = "原因不能超过500字")
    private String reason;

    /** 督导预约ID（可选；不传时按该儿童最近一条待处理预约处理） */
    private Long appointmentId;

    /** 确认时间（yyyy-MM-dd HH:mm 或 yyyy-MM-dd'T'HH:mm） */
    private String confirmTime;

    /** 方式（1电话 2到店 3线上会议） */
    private String way;

    /** 治疗师ID（默认当前登录人） */
    private Long therapistId;

    /** 完成记录 / 备注 */
    @Size(max = 500, message = "记录不能超过500字")
    private String note;
}
