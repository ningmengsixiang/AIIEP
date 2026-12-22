package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusServiceLogBo;
import org.dromara.focus.domain.vo.FocusServiceLogVo;
import org.dromara.focus.domain.vo.FocusServiceSummaryVo;
import org.dromara.focus.service.IFocusServiceLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 救助服务记录接口（F9.2 / T23）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/rescue/service-log")
public class FocusServiceLogController {

    private final IFocusServiceLogService serviceLogService;

    @SaCheckPermission("focus:serviceLog:list")
    @GetMapping({"", "/list"})
    public TableDataInfo<FocusServiceLogVo> list(@RequestParam(required = false) Long rescueId,
                                                 @RequestParam(required = false) Long childId,
                                                 @RequestParam(required = false) String childName,
                                                 @RequestParam(required = false) String serviceItem,
                                                 @RequestParam(required = false) String guardianConfirmed,
                                                 @RequestParam(required = false) LocalDate from,
                                                 @RequestParam(required = false) LocalDate to,
                                                 PageQuery pageQuery) {
        FocusServiceLogBo bo = new FocusServiceLogBo();
        bo.setRescueId(rescueId);
        bo.setChildId(childId);
        bo.setChildName(childName);
        bo.setServiceItem(serviceItem);
        bo.setGuardianConfirmed(guardianConfirmed);
        bo.setFrom(from);
        bo.setTo(to);
        return serviceLogService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:serviceLog:list")
    @GetMapping("/{id}")
    public R<FocusServiceLogVo> get(@PathVariable Long id) {
        return R.ok(serviceLogService.queryById(id));
    }

    @SaCheckPermission("focus:serviceLog:list")
    @GetMapping("/summary")
    public R<FocusServiceSummaryVo> summary(@RequestParam Long rescueId,
                                            @RequestParam(required = false) String period) {
        return R.ok(serviceLogService.querySummary(rescueId, period));
    }

    @SaCheckPermission("focus:serviceLog:add")
    @Log(title = "服务记录新增", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Long> add(@RequestBody FocusServiceLogBo bo) {
        return R.ok(serviceLogService.add(bo));
    }

    @SaCheckPermission("focus:serviceLog:edit")
    @Log(title = "服务记录修改", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@RequestBody FocusServiceLogBo bo) {
        serviceLogService.edit(bo);
        return R.ok();
    }

    @SaCheckPermission("focus:serviceLog:confirm")
    @Log(title = "服务记录监护人确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/confirm")
    public R<FocusServiceLogVo> confirm(@PathVariable Long id) {
        return R.ok(serviceLogService.confirm(id));
    }
}