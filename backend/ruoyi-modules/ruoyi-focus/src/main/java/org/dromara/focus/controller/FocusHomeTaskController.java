package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.*;
import org.dromara.focus.domain.vo.FocusHomeTaskVo;
import org.dromara.focus.service.IFocusHomeTaskService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 家庭任务与远程督导管理端接口（F17.2 / F17.4 / F17.9 / T32，菜单 20131 / 20132）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/family/task")
public class FocusHomeTaskController extends BaseController {

    private final IFocusHomeTaskService homeTaskService;

    @SaCheckPermission("focus:homeTask:query")
    @GetMapping("/list")
    public TableDataInfo<FocusHomeTaskVo> list(FocusHomeTaskBo bo, PageQuery pageQuery) {
        return homeTaskService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:homeTask:add")
    @Log(title = "家庭任务下发", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusHomeTaskVo> issue(@Validated @RequestBody FocusHomeTaskSaveBo bo) {
        return R.ok(homeTaskService.issue(bo));
    }

    @SaCheckPermission("focus:homeTask:add")
    @Log(title = "家庭任务批量下发", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public R<List<FocusHomeTaskVo>> issueBatch(@Validated @RequestBody FocusHomeTaskBatchBo bo) {
        return R.ok(homeTaskService.issueBatch(bo));
    }

    @SaCheckPermission("focus:homeTask:add")
    @Log(title = "家庭任务媒体上传", businessType = BusinessType.INSERT)
    @PostMapping("/media/upload")
    public R<Map<String, Object>> uploadMedia(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "kind", required = false) String kind) {
        return R.ok(homeTaskService.uploadMedia(file, kind));
    }

    @SaCheckPermission("focus:homeTask:query")
    @GetMapping("/{id}")
    public R<FocusHomeTaskVo> detail(@PathVariable Long id) {
        return R.ok(homeTaskService.detail(id));
    }

    @SaCheckPermission("focus:homeTask:edit")
    @Log(title = "家庭任务编辑", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<FocusHomeTaskVo> update(@PathVariable Long id, @Validated @RequestBody FocusHomeTaskEditBo bo) {
        return R.ok(homeTaskService.update(id, bo));
    }

    @SaCheckPermission("focus:homeTask:close")
    @Log(title = "家庭任务关闭", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public R<FocusHomeTaskVo> close(@PathVariable Long id,
                                    @Validated @RequestBody FocusHomeTaskActionBo bo) {
        return R.ok(homeTaskService.close(id, bo));
    }

    @SaCheckPermission("focus:homeTask:comment")
    @Log(title = "家庭任务点评", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/comment")
    public R<FocusHomeTaskVo> comment(@PathVariable Long id,
                                      @Validated @RequestBody FocusHomeTaskCommentBo bo) {
        return R.ok(homeTaskService.comment(id, bo));
    }

    @SaCheckPermission("focus:homeTask:supervision")
    @Log(title = "督导预约确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/supervision/confirm")
    public R<FocusHomeTaskVo> confirmSupervision(@PathVariable Long id,
                                                 @RequestBody(required = false) FocusHomeTaskActionBo bo) {
        return R.ok(homeTaskService.confirmSupervision(id, bo));
    }

    @SaCheckPermission("focus:homeTask:supervision")
    @Log(title = "督导预约完成", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/supervision/finish")
    public R<FocusHomeTaskVo> finishSupervision(@PathVariable Long id,
                                                @RequestBody(required = false) FocusHomeTaskActionBo bo) {
        return R.ok(homeTaskService.finishSupervision(id, bo));
    }

    @SaCheckPermission("focus:homeTask:supervision")
    @Log(title = "督导预约取消", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/supervision/cancel")
    public R<FocusHomeTaskVo> cancelSupervision(@PathVariable Long id,
                                                @Validated @RequestBody FocusHomeTaskActionBo bo) {
        return R.ok(homeTaskService.cancelSupervision(id, bo));
    }
}
