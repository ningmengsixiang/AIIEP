package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusAssessTaskBo;
import org.dromara.focus.domain.bo.FocusDimensionBo;
import org.dromara.focus.domain.bo.FocusGoalLibraryBo;
import org.dromara.focus.domain.bo.FocusLevelBo;
import org.dromara.focus.domain.bo.FocusLevelStatusBo;
import org.dromara.focus.domain.bo.FocusTemplateBo;
import org.dromara.focus.domain.bo.FocusThresholdVersionBo;
import org.dromara.focus.domain.vo.FocusDimensionVo;
import org.dromara.focus.domain.vo.FocusGoalLibraryVo;
import org.dromara.focus.domain.vo.FocusLevelVo;
import org.dromara.focus.domain.vo.FocusTemplateVo;
import org.dromara.focus.domain.vo.FocusThresholdVersionVo;
import org.dromara.focus.service.IFocusConfigService;
import org.dromara.focus.service.IFocusGoalLibraryService;
import org.dromara.focus.service.IFocusLevelService;
import org.dromara.focus.service.IFocusTemplateService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 评估配置中心接口（F12.1 / F12.2 / SDD T10）
 *
 * <p>维度 / 评估任务 / 阈值版本按当前租户隔离；被评估明细引用的任务不可修改，只能新建版本。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/config")
public class FocusConfigController extends BaseController {

    private final IFocusConfigService configService;
    private final IFocusGoalLibraryService goalLibraryService;
    private final IFocusTemplateService templateService;
    private final IFocusLevelService levelService;

    /** 维度与评估任务配置树（可筛选关键字 / 维度状态） */
    @SaCheckPermission("focus:config:dimension")
    @GetMapping("/dimension/list")
    public R<List<FocusDimensionVo>> dimensionList(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String status) {
        return R.ok(configService.queryDimensionList(keyword, status));
    }

    /** 新增维度 */
    @SaCheckPermission("focus:config:dimension:add")
    @Log(title = "评估维度配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/dimension")
    public R<Long> addDimension(@Valid @RequestBody FocusDimensionBo bo) {
        return R.ok(configService.addDimension(bo));
    }

    /** 修改维度 */
    @SaCheckPermission("focus:config:dimension:edit")
    @Log(title = "评估维度配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/dimension")
    public R<Void> editDimension(@Valid @RequestBody FocusDimensionBo bo) {
        configService.editDimension(bo);
        return R.ok();
    }

    /** 新增评估任务（同任务编码 + 新版本 = 新建版本） */
    @SaCheckPermission("focus:config:dimension:add")
    @Log(title = "评估任务配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/task")
    public R<Long> addTask(@Valid @RequestBody FocusAssessTaskBo bo) {
        return R.ok(configService.addTask(bo));
    }

    /** 修改评估任务（已被评估引用时拒绝，需新建版本） */
    @SaCheckPermission("focus:config:dimension:edit")
    @Log(title = "评估任务配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/task")
    public R<Void> editTask(@Valid @RequestBody FocusAssessTaskBo bo) {
        configService.editTask(bo);
        return R.ok();
    }

    /** 阈值版本列表 */
    @SaCheckPermission("focus:config:threshold")
    @GetMapping("/threshold/list")
    public R<List<FocusThresholdVersionVo>> thresholdList() {
        return R.ok(configService.queryThresholdList());
    }

    /** 新增阈值版本（未校准） */
    @SaCheckPermission("focus:config:threshold:add")
    @Log(title = "阈值版本配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/threshold")
    public R<Long> addThreshold(@Valid @RequestBody FocusThresholdVersionBo bo) {
        return R.ok(configService.addThreshold(bo));
    }

    /** 标记阈值版本已校准 */
    @SaCheckPermission("focus:config:threshold:calibrate")
    @Log(title = "阈值版本配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/threshold/{id}/calibrate")
    public R<Void> calibrateThreshold(@PathVariable Long id) {
        configService.calibrateThreshold(id);
        return R.ok();
    }

    // ==================== 目标库（F4.4 / F12.3） ====================

    /** 目标库列表（按维度 / 年龄段 / 难度 / 状态 / 关键字筛选） */
    @SaCheckPermission("focus:config:goal")
    @GetMapping("/goal-library")
    public R<List<FocusGoalLibraryVo>> goalLibraryList(@RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String dimensionCode,
                                                       @RequestParam(required = false) String ageRange,
                                                       @RequestParam(required = false) String difficulty,
                                                       @RequestParam(required = false) String status) {
        return R.ok(goalLibraryService.queryGoalLibrary(keyword, dimensionCode, ageRange, difficulty, status));
    }

    /** 新增目标库条目 */
    @SaCheckPermission("focus:config:goal:add")
    @Log(title = "目标库配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/goal-library")
    public R<Long> addGoalLibrary(@Valid @RequestBody FocusGoalLibraryBo bo) {
        return R.ok(goalLibraryService.addGoalLibrary(bo));
    }

    /** 修改目标库条目 */
    @SaCheckPermission("focus:config:goal:edit")
    @Log(title = "目标库配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/goal-library")
    public R<Void> editGoalLibrary(@Valid @RequestBody FocusGoalLibraryBo bo) {
        goalLibraryService.editGoalLibrary(bo);
        return R.ok();
    }

    /** 删除目标库条目（逻辑删除） */
    @SaCheckPermission("focus:config:goal:remove")
    @Log(title = "目标库配置", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/goal-library/{id}")
    public R<Void> removeGoalLibrary(@PathVariable Long id) {
        goalLibraryService.removeGoalLibrary(id);
        return R.ok();
    }

    // ==================== 模板配置（F4.12 / F12.3） ====================

    /** 模板列表（按模板类型 / 状态 / 关键字筛选） */
    @SaCheckPermission("focus:config:template")
    @GetMapping("/template")
    public R<List<FocusTemplateVo>> templateList(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String tplType,
                                                 @RequestParam(required = false) String status) {
        return R.ok(templateService.queryTemplateList(keyword, tplType, status));
    }

    /** 新增模板（同类型版本唯一；强制字段锁定） */
    @SaCheckPermission("focus:config:template:add")
    @Log(title = "模板配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/template")
    public R<Long> addTemplate(@Valid @RequestBody FocusTemplateBo bo) {
        return R.ok(templateService.addTemplate(bo));
    }

    /** 修改模板（强制字段不可删除或修改；章节须保留全部强制字段） */
    @SaCheckPermission("focus:config:template:edit")
    @Log(title = "模板配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/template")
    public R<Void> editTemplate(@Valid @RequestBody FocusTemplateBo bo) {
        templateService.editTemplate(bo);
        return R.ok();
    }


    // ==================== 关卡库（F12.3 / T17） ====================

    /** 关卡库列表（关键字 / 难度 / 状态 / 形态筛选） */
    @SaCheckPermission("focus:config:level")
    @GetMapping("/level")
    public R<List<FocusLevelVo>> levelList(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String difficulty,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) String gameType) {
        return R.ok(levelService.queryLevelList(keyword, difficulty, status, gameType));
    }

    /** 新增关卡 */
    @SaCheckPermission("focus:config:level:add")
    @Log(title = "关卡库配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/level")
    public R<Long> addLevel(@Valid @RequestBody FocusLevelBo bo) {
        return R.ok(levelService.addLevel(bo));
    }

    /** 修改关卡 */
    @SaCheckPermission("focus:config:level:edit")
    @Log(title = "关卡库配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/level")
    public R<Void> editLevel(@Valid @RequestBody FocusLevelBo bo) {
        levelService.editLevel(bo);
        return R.ok();
    }

    /** 关卡上下架（1上架 0下架） */
    @SaCheckPermission("focus:config:level:status")
    @Log(title = "关卡库配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/level/{id}/status")
    public R<Void> changeLevelStatus(@PathVariable Long id, @Valid @RequestBody FocusLevelStatusBo bo) {
        levelService.changeStatus(id, bo);
        return R.ok();
    }
}
