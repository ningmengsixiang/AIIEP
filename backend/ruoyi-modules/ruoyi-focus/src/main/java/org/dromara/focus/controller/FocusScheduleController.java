package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusScheduleAttendanceBo;
import org.dromara.focus.domain.bo.FocusScheduleBo;
import org.dromara.focus.domain.vo.FocusScheduleWeekVo;
import org.dromara.focus.service.IFocusScheduleService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 排课与考勤接口（F5.2 / SDD T17）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/schedule")
public class FocusScheduleController extends BaseController {

    private final IFocusScheduleService scheduleService;

    /** 周视图（start 所在周的周一至周日，按数据范围过滤） */
    @SaCheckPermission("focus:schedule:list")
    @GetMapping("/week")
    public R<FocusScheduleWeekVo> week(@RequestParam(required = false) String start,
                                       @RequestParam(required = false) Long deptId,
                                       @RequestParam(required = false) Long implementerId) {
        return R.ok(scheduleService.queryWeek(start, deptId, implementerId));
    }

    /** 新增排课 */
    @SaCheckPermission("focus:schedule:add")
    @Log(title = "排课与考勤", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Valid @RequestBody FocusScheduleBo bo) {
        return R.ok(scheduleService.addSchedule(bo));
    }

    /** 修改排课 */
    @SaCheckPermission("focus:schedule:edit")
    @Log(title = "排课与考勤", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Valid @RequestBody FocusScheduleBo bo) {
        scheduleService.editSchedule(bo);
        return R.ok();
    }

    /** 记录 / 修改考勤 */
    @SaCheckPermission("focus:schedule:attendance")
    @Log(title = "排课与考勤", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{id}/attendance")
    public R<Void> attendance(@PathVariable Long id,
                              @Valid @RequestBody FocusScheduleAttendanceBo bo) {
        scheduleService.recordAttendance(id, bo);
        return R.ok();
    }
}