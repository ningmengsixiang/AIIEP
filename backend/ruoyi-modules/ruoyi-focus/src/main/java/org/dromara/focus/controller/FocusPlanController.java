package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusPlanBo;
import org.dromara.focus.domain.bo.FocusPlanCloseBo;
import org.dromara.focus.domain.bo.FocusPlanCreateBo;
import org.dromara.focus.domain.bo.FocusPlanGoalBo;
import org.dromara.focus.domain.bo.FocusPlanReviewBo;
import org.dromara.focus.domain.bo.FocusPlanReviseBo;
import org.dromara.focus.domain.bo.FocusPlanServiceBo;
import org.dromara.focus.domain.bo.FocusPlanSignBo;
import org.dromara.focus.domain.bo.FocusPlanUpdateBo;
import org.dromara.focus.domain.vo.FocusPlanBoardVo;
import org.dromara.focus.domain.vo.FocusPlanCompareVo;
import org.dromara.focus.domain.vo.FocusPlanDetailVo;
import org.dromara.focus.domain.vo.FocusPlanSignVo;
import org.dromara.focus.domain.vo.FocusPlanVersionVo;
import org.dromara.focus.domain.vo.FocusPlanVo;
import org.dromara.focus.service.IFocusPlanService;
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
 * 个别化计划接口（IEP / IRP / 送教上门教育康复方案，SDD 4.4 T14）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/plan")
public class FocusPlanController extends BaseController {

    private final IFocusPlanService planService;

    /** 计划分页列表（按儿童数据范围过滤，含当前版本标记） */
    @SaCheckPermission("focus:plan:list")
    @GetMapping("/list")
    public TableDataInfo<FocusPlanVo> list(FocusPlanBo bo, PageQuery pageQuery) {
        return planService.queryPageList(bo, pageQuery);
    }

    /** 计划详情（目标、服务、会议、签字、评量、版本链、评估依据） */
    @SaCheckPermission("focus:plan:query")
    @GetMapping("/{id}")
    public R<FocusPlanDetailVo> detail(@PathVariable Long id) {
        return R.ok(planService.queryDetail(id));
    }

    /** 新建计划草稿（F4.1–F4.3；R03 评估已完成 / R04 同类型唯一） */
    @SaCheckPermission("focus:plan:add")
    @Log(title = "个别化计划", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/draft")
    public R<Long> createDraft(@Validated @RequestBody FocusPlanCreateBo bo) {
        return R.ok(planService.createDraft(bo));
    }

    /** 更新草稿基础信息（仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/draft")
    public R<Void> updateDraft(@Validated @RequestBody FocusPlanUpdateBo bo) {
        planService.updateDraft(bo);
        return R.ok();
    }

    /** 新增目标（仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/goal")
    public R<Long> addGoal(@Validated @RequestBody FocusPlanGoalBo bo) {
        return R.ok(planService.addGoal(bo));
    }

    /** 修改目标（仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/goal")
    public R<Void> updateGoal(@Validated @RequestBody FocusPlanGoalBo bo) {
        planService.updateGoal(bo);
        return R.ok();
    }

    /** 删除目标（逻辑删除，仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/goal/{goalId}")
    public R<Void> deleteGoal(@PathVariable Long goalId) {
        planService.deleteGoal(goalId);
        return R.ok();
    }

    /** 新增支持服务（仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/service")
    public R<Long> addService(@Validated @RequestBody FocusPlanServiceBo bo) {
        return R.ok(planService.addService(bo));
    }

    /** 修改支持服务（仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/service")
    public R<Void> updateService(@Validated @RequestBody FocusPlanServiceBo bo) {
        planService.updateService(bo);
        return R.ok();
    }

    /** 删除支持服务（逻辑删除，仅草稿） */
    @SaCheckPermission("focus:plan:edit")
    @Log(title = "个别化计划", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/service/{id}")
    public R<Void> deleteService(@PathVariable Long id) {
        planService.deleteService(id);
        return R.ok();
    }

    /** 提交审议（0→1，校验长期 / 短期目标与短期六项量化字段） */
    @SaCheckPermission("focus:plan:submit")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id) {
        planService.submit(id);
        return R.ok();
    }

    /** 审核（1→2 通过 / 1→0 退回并记录原因） */
    @SaCheckPermission("focus:plan:review")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id, @Validated @RequestBody FocusPlanReviewBo bo) {
        planService.review(id, bo);
        return R.ok();
    }

    /** 签字生效（2→3；监护人签字 + 机构签发双签齐全） */
    @SaCheckPermission("focus:plan:sign")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/sign")
    public R<FocusPlanSignVo> sign(@PathVariable Long id, @RequestBody(required = false) FocusPlanSignBo bo) {
        return R.ok(planService.sign(id, bo));
    }

    /** 发起修订（3/4/5 → 复制 vN+1 草稿，返回新草稿ID） */
    @SaCheckPermission("focus:plan:revise")
    @Log(title = "个别化计划", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/{id}/revise")
    public R<Long> revise(@PathVariable Long id, @Validated @RequestBody FocusPlanReviseBo bo) {
        return R.ok(planService.revise(id, bo));
    }

    /** 结案（4/5→6，写入结案总结，结案后只读） */
    @SaCheckPermission("focus:plan:close")
    @Log(title = "个别化计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/close")
    public R<Void> close(@PathVariable Long id, @Validated @RequestBody FocusPlanCloseBo bo) {
        planService.close(id, bo);
        return R.ok();
    }

    /** 版本链列表 */
    @SaCheckPermission("focus:plan:query")
    @GetMapping("/{id}/versions")
    public R<List<FocusPlanVersionVo>> versions(@PathVariable Long id) {
        return R.ok(planService.versions(id));
    }

    /** 版本差异对比（oldId / newId） */
    @SaCheckPermission("focus:plan:query")
    @GetMapping("/compare")
    public R<FocusPlanCompareVo> compare(@RequestParam(required = false) Long oldId,
                                         @RequestParam(required = false) Long newId) {
        return R.ok(planService.compare(oldId, newId));
    }

    /** 执行看板（目标状态、训练场次 / 时长、周计划完成率、超期提示） */
    @SaCheckPermission("focus:plan:query")
    @GetMapping("/{id}/board")
    public R<FocusPlanBoardVo> board(@PathVariable Long id) {
        return R.ok(planService.board(id));
    }
}