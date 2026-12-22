package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusGuidanceContentBo;
import org.dromara.focus.domain.bo.FocusGuidanceReasonBo;
import org.dromara.focus.domain.vo.FocusGuidanceContentVo;
import org.dromara.focus.service.IFocusFamilySupportService;
import org.dromara.focus.service.LocalMediaService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 管理端居家干预指导库（20133，F17.3 / T33）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/family/library")
public class FocusFamilyLibraryController extends BaseController {

    private final IFocusFamilySupportService supportService;
    private final LocalMediaService localMediaService;

    @SaCheckPermission("focus:guidance:query")
    @GetMapping("/list")
    public TableDataInfo<FocusGuidanceContentVo> list(@RequestParam(required = false) String dimension,
                                                      @RequestParam(required = false) Integer age,
                                                      @RequestParam(required = false) String scene,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(required = false) String keyword,
                                                      PageQuery pageQuery) {
        return supportService.guidanceList(dimension, age, scene, status, keyword, pageQuery);
    }

    @SaCheckPermission("focus:guidance:query")
    @GetMapping("/{id}")
    public R<FocusGuidanceContentVo> detail(@PathVariable Long id) {
        return R.ok(supportService.guidanceDetail(id));
    }

    @SaCheckPermission("focus:guidance:add")
    @Log(title = "居家干预指导库", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusGuidanceContentVo> create(@Validated @RequestBody FocusGuidanceContentBo bo) {
        return R.ok(supportService.guidanceCreate(bo));
    }

    @SaCheckPermission("focus:guidance:edit")
    @Log(title = "居家干预指导库", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<FocusGuidanceContentVo> update(@PathVariable Long id,
                                            @Validated @RequestBody FocusGuidanceContentBo bo) {
        return R.ok(supportService.guidanceUpdate(id, bo));
    }

    @SaCheckPermission("focus:guidance:submit")
    @Log(title = "居家干预指导库提交审核", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/submit")
    public R<FocusGuidanceContentVo> submit(@PathVariable Long id) {
        return R.ok(supportService.guidanceSubmit(id));
    }

    @SaCheckPermission("focus:guidance:approve")
    @Log(title = "居家干预指导库审核上架", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/approve")
    public R<FocusGuidanceContentVo> approve(@PathVariable Long id) {
        return R.ok(supportService.guidanceApprove(id));
    }

    @SaCheckPermission("focus:guidance:offline")
    @Log(title = "居家干预指导库下架", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/offline")
    public R<FocusGuidanceContentVo> offline(@PathVariable Long id,
                                             @Validated @RequestBody FocusGuidanceReasonBo bo) {
        return R.ok(supportService.guidanceOffline(id, bo.getReason()));
    }

    @SaCheckPermission(value = {"focus:guidance:add", "focus:guidance:edit"}, mode = cn.dev33.satoken.annotation.SaMode.OR)
    @PostMapping("/media/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(value = "kind", required = false) String kind) {
        return R.ok(localMediaService.store(file, kind));
    }
}
