package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusScheduleAttendanceBo;
import org.dromara.focus.domain.bo.FocusScheduleBo;
import org.dromara.focus.domain.vo.FocusScheduleWeekVo;

/**
 * 排课与考勤服务（F5.2 / AC-09 / T17）
 *
 * @author aiep-focus
 */
public interface IFocusScheduleService {

    /** 周视图（start 所在周的周一至周日；可按儿童部门 / 实施人筛选） */
    FocusScheduleWeekVo queryWeek(String start, Long deptId, Long implementerId);

    /** 新增排课（可关联生效且无待确认变更的训练计划项） */
    Long addSchedule(FocusScheduleBo bo);

    /** 修改排课（保留考勤记录；已关联训练场次不可更换儿童 / 计划项） */
    void editSchedule(FocusScheduleBo bo);

    /** 记录 / 修改考勤（1到场 2迟到 3请假 4缺勤；可选关联训练场次） */
    void recordAttendance(Long id, FocusScheduleAttendanceBo bo);
}