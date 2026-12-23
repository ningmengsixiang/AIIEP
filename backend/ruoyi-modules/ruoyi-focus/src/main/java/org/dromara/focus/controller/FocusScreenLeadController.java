package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusScreenLeadService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 管理端机构筛查线索（20101 / 20102，按钮 20200-20206 / T37） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/screen/lead")
public class FocusScreenLeadController extends BaseController {

    private final IFocusScreenLeadService leadService;

    @SaCheckPermission("focus:screenLead:query")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String source,
                                                   @RequestParam(required = false) Long ownerUserId,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String beginDate,
                                                   @RequestParam(required = false) String endDate,
                                                   PageQuery pageQuery) {
        Map<String, Object> q = new java.util.HashMap<>();
        q.put("status", status);
        q.put("source", source);
        q.put("ownerUserId", ownerUserId);
        q.put("keyword", keyword);
        q.put("beginDate", beginDate);
        q.put("endDate", endDate);
        return leadService.page(q, pageQuery);
    }

    @SaCheckPermission("focus:screenLead:query")
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(leadService.stats());
    }

    @SaCheckPermission("focus:screenLead:query")
    @GetMapping("/owners")
    public R<List<Map<String, Object>>> owners() {
        return R.ok(leadService.ownerOptions());
    }

    @SaCheckPermission("focus:screenLead:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(leadService.detail(id));
    }

    @SaCheckPermission("focus:screenLead:assign")
    @Log(title = "筛查线索分配", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/assign")
    public R<Map<String, Object>> assign(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(leadService.assign(id, body));
    }

    @SaCheckPermission("focus:screenLead:follow")
    @Log(title = "筛查线索跟进", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/move")
    public R<Map<String, Object>> move(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(leadService.move(id, body));
    }

    @SaCheckPermission("focus:screenLead:convert")
    @Log(title = "筛查线索转建档", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/convert")
    public R<Map<String, Object>> convert(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(leadService.convert(id, body));
    }

    @SaCheckPermission("focus:screenLead:close")
    @Log(title = "筛查线索关闭", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public R<Map<String, Object>> close(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(leadService.close(id, body));
    }

    @SaCheckPermission("focus:screenLead:reopen")
    @Log(title = "筛查线索重开", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/reopen")
    public R<Map<String, Object>> reopen(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(leadService.reopen(id, body));
    }
}
