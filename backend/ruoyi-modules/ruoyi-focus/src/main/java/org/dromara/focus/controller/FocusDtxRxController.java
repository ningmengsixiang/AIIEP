package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusDtxRxService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/** 管理端数字疗法处方（20122 / 20123 / T39）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/dtx/rx")
public class FocusDtxRxController extends BaseController {

    private final IFocusDtxRxService rxService;

    @SaCheckPermission("focus:dtxRx:query")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) Long childId,
                                                   PageQuery pageQuery) {
        Map<String, Object> q = new HashMap<>();
        q.put("keyword", keyword); q.put("status", status); q.put("childId", childId);
        return rxService.page(q, pageQuery);
    }

    @SaCheckPermission("focus:dtxRx:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(rxService.detail(id));
    }

    @SaCheckPermission("focus:dtxRx:add")
    @Log(title = "数字疗法处方开方", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return R.ok(rxService.create(body));
    }

    @SaCheckPermission("focus:dtxRx:edit")
    @Log(title = "数字疗法处方编辑", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return R.ok(rxService.update(id, body));
    }

    @SaCheckPermission("focus:dtxRx:start")
    @Log(title = "数字疗法处方开始", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/start")
    public R<Map<String, Object>> start(@PathVariable Long id) {
        return R.ok(rxService.start(id));
    }

    @SaCheckPermission("focus:dtxRx:stop")
    @Log(title = "数字疗法处方停用", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/stop")
    public R<Map<String, Object>> stop(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return R.ok(rxService.stop(id, body));
    }

    @SaCheckPermission("focus:dtxRx:complete")
    @Log(title = "数字疗法处方完成", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/complete")
    public R<Map<String, Object>> complete(@PathVariable Long id) {
        return R.ok(rxService.complete(id));
    }

    @SaCheckPermission("focus:dtxRx:query")
    @PostMapping("/{id}/pair-code")
    public R<Map<String, Object>> pairCode(@PathVariable Long id) {
        return R.ok(rxService.createPairCode(id));
    }
}
