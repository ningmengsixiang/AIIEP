package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusTrainingPlanBo;
import org.dromara.focus.domain.bo.FocusTrainingPlanResolveBo;
import org.dromara.focus.domain.vo.FocusTrainingPlanVo;
import org.dromara.focus.service.IFocusTrainingPlanService;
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
 * 训练计划项接口（F5.1 / SDD T17）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/training-plan")
public class FocusTrainingPlanController extends BaseController {

    private final IFocusTrainingPlanService trainingPlanService;

    /** 训练计划项分页列表（按儿童数据范围过滤） */
    @SaCheckPermission("focus:trainPlan:list")
    @GetMapping("/list")
    public TableDataInfo<FocusTrainingPlanVo> list(@RequestParam(required = false) Long childId,
                                                   @RequestParam(required = false) Long planId,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String execStatus,
                                                   @RequestParam(required = false) String changeFlag,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Long implementerId,
                                                   PageQuery pageQuery) {
        return trainingPlanService.queryPageList(childId, planId, status, execStatus, changeFlag, keyword,
            implementerId, pageQuery);
    }

    /** 新增训练计划项 */
    @SaCheckPermission("focus:trainPlan:add")
    @Log(title = "训练计划项", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Valid @RequestBody FocusTrainingPlanBo bo) {
        return R.ok(trainingPlanService.addTrainingPlan(bo));
    }

    /** 修改训练计划项（仅生效且无待确认目标变更） */
    @SaCheckPermission("focus:trainPlan:edit")
    @Log(title = "训练计划项", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Valid @RequestBody FocusTrainingPlanBo bo) {
        trainingPlanService.editTrainingPlan(bo);
        return R.ok();
    }

    /** 停用训练计划项 */
    @SaCheckPermission("focus:trainPlan:disable")
    @Log(title = "训练计划项", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id) {
        trainingPlanService.disableTrainingPlan(id);
        return R.ok();
    }

    /** 目标变更确认（keep / replace / void） */
    @SaCheckPermission("focus:trainPlan:resolve")
    @Log(title = "训练计划项", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/resolve-change")
    public R<Void> resolveChange(@PathVariable Long id,
                                 @Valid @RequestBody FocusTrainingPlanResolveBo bo) {
        trainingPlanService.resolveChange(id, bo);
        return R.ok();
    }
}