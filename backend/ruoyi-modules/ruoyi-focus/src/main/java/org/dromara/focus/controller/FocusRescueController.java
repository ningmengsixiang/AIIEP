package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusRescueAuditBo;
import org.dromara.focus.domain.bo.FocusRescueRecordBo;
import org.dromara.focus.domain.vo.FocusRescueRecordVo;
import org.dromara.focus.service.IFocusRescueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 救助对象接口（F9.1 / T23）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/rescue")
public class FocusRescueController {

    private final IFocusRescueService rescueService;

    @SaCheckPermission("focus:rescue:list")
    @GetMapping({"/record", "/record/list"})
    public TableDataInfo<FocusRescueRecordVo> list(FocusRescueRecordBo bo, PageQuery pageQuery) {
        return rescueService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:rescue:list")
    @GetMapping("/record/{id}")
    public R<FocusRescueRecordVo> get(@PathVariable Long id) {
        return R.ok(rescueService.queryById(id));
    }

    @SaCheckPermission("focus:rescue:add")
    @Log(title = "救助对象登记", businessType = BusinessType.INSERT)
    @PostMapping("/record")
    public R<Long> add(@RequestBody FocusRescueRecordBo bo) {
        return R.ok(rescueService.add(bo));
    }

    @SaCheckPermission("focus:rescue:edit")
    @Log(title = "救助对象修改", businessType = BusinessType.UPDATE)
    @PutMapping("/record")
    public R<Void> edit(@RequestBody FocusRescueRecordBo bo) {
        rescueService.edit(bo);
        return R.ok();
    }

    @SaCheckPermission("focus:rescue:audit")
    @Log(title = "救助对象审核", businessType = BusinessType.UPDATE)
    @PostMapping("/record/{id}/audit")
    public R<FocusRescueRecordVo> audit(@PathVariable Long id, @RequestBody FocusRescueAuditBo bo) {
        return R.ok(rescueService.audit(id, bo));
    }
}