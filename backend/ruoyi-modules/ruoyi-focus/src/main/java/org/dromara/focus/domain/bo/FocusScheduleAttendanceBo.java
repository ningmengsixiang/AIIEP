package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 考勤记录入参（PUT /focus/schedule/{id}/attendance）
 *
 * @author aiep-focus
 */
@Data
public class FocusScheduleAttendanceBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 考勤（0未到 1到场 2迟到 3请假 4缺勤） */
    private String attendance;
    /** 可选关联训练场次ID */
    private String sessionId;
}
