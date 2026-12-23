package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusDtxSceneService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/** 管理端数字疗法场景库（20121 / T38）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/dtx/scene")
public class FocusDtxSceneController extends BaseController {

    private final IFocusDtxSceneService sceneService;

    @SaCheckPermission("focus:dtxScene:query")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String sceneType,
                                                   @RequestParam(required = false) String carrier,
                                                   PageQuery pageQuery) {
        Map<String, Object> q = new HashMap<>();
        q.put("keyword", keyword); q.put("status", status); q.put("sceneType", sceneType); q.put("carrier", carrier);
        return sceneService.page(q, pageQuery);
    }

    @SaCheckPermission("focus:dtxScene:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(sceneService.detail(id));
    }

    @SaCheckPermission("focus:dtxScene:add")
    @Log(title = "数字疗法场景新增", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return R.ok(sceneService.create(body));
    }

    @SaCheckPermission("focus:dtxScene:edit")
    @Log(title = "数字疗法场景编辑", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return R.ok(sceneService.update(id, body));
    }

    @SaCheckPermission("focus:dtxScene:submit")
    @Log(title = "数字疗法场景提交", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/submit")
    public R<Map<String, Object>> submit(@PathVariable Long id) {
        return R.ok(sceneService.submit(id));
    }

    @SaCheckPermission("focus:dtxScene:approve")
    @Log(title = "数字疗法场景审核", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/approve")
    public R<Map<String, Object>> approve(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(sceneService.approve(id, body));
    }

    @SaCheckPermission("focus:dtxScene:offline")
    @Log(title = "数字疗法场景下架", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/offline")
    public R<Map<String, Object>> offline(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(sceneService.offline(id, body));
    }

    @SaCheckPermission("focus:dtxScene:newVersion")
    @Log(title = "数字疗法场景新版本", businessType = BusinessType.INSERT)
    @PostMapping("/{id}/new-version")
    public R<Map<String, Object>> newVersion(@PathVariable Long id) {
        return R.ok(sceneService.newVersion(id));
    }
}
