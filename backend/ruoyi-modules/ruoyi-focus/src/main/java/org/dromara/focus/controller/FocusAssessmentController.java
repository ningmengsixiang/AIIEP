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
import org.dromara.focus.domain.bo.FocusAssessmentBo;
import org.dromara.focus.domain.bo.FocusAssessmentInvalidateBo;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusAssessmentReviewBo;
import org.dromara.focus.domain.bo.FocusAssessmentStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareVo;
import org.dromara.focus.domain.vo.FocusAssessmentDetailVo;
import org.dromara.focus.domain.vo.FocusAssessmentExportVo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusAssessmentReferenceVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportVo;
import org.dromara.focus.domain.vo.FocusAssessmentVo;
import org.dromara.focus.service.IFocusAssessmentService;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评估管理接口（F3.1–F3.9，SDD 4.4 T11）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/assessment")
public class FocusAssessmentController extends BaseController {

    private final IFocusAssessmentService assessmentService;

    /** 评估分页列表（按儿童数据范围过滤） */
    @SaCheckPermission("focus:assessment:list")
    @GetMapping("/list")
    public TableDataInfo<FocusAssessmentVo> list(FocusAssessmentBo bo, PageQuery pageQuery) {
        return assessmentService.queryPageList(bo, pageQuery);
    }

    /** 可引用评估列表（仅 status=3 已完成，按儿童；待复核 / 进行中不可选，AC-04） */
    @SaCheckPermission("focus:plan:add")
    @GetMapping("/referenceable")
    public R<List<FocusAssessmentReferenceVo>> referenceable(@RequestParam(required = false) Long childId) {
        return R.ok(assessmentService.listReferenceable(childId));
    }

    /** 评估详情（9 维度任务配置、明细、得分、复核信息） */
    @SaCheckPermission("focus:assessment:query")
    @GetMapping("/{id}")
    public R<FocusAssessmentDetailVo> detail(@PathVariable Long id) {
        return R.ok(assessmentService.queryDetail(id));
    }

    /** 发起评估（校验同意、在训状态、同类型进行中 / 待复核唯一） */
    @SaCheckPermission("focus:assessment:start")
    @Log(title = "评估管理", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/start")
    public R<Long> start(@Validated @RequestBody FocusAssessmentStartBo bo) {
        return R.ok(assessmentService.start(bo));
    }

    /** 保存单条表现项明细（仅进行中可写；同 item_key 覆盖） */
    @SaCheckPermission("focus:assessment:edit")
    @Log(title = "评估管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/item")
    public R<FocusAssessmentItemVo> recordItem(@PathVariable Long id,
                                               @Validated @RequestBody FocusAssessmentItemBo bo) {
        return R.ok(assessmentService.recordItem(id, bo));
    }

    /** 删除表现项明细（仅进行中可删） */
    @SaCheckPermission("focus:assessment:edit")
    @Log(title = "评估管理", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/item/{itemId}")
    public R<Void> deleteItem(@PathVariable Long itemId) {
        assessmentService.deleteItem(itemId);
        return R.ok();
    }

    /** 提交复核（1→2，校验各维度覆盖并生成维度得分 / 总分） */
    @SaCheckPermission("focus:assessment:submit")
    @Log(title = "评估管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id) {
        assessmentService.submit(id);
        return R.ok();
    }

    /** 复核（2→3 通过 / 2→1 退回；受 focus.review.self.allow 控制） */
    @SaCheckPermission("focus:assessment:review")
    @Log(title = "评估管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id, @Validated @RequestBody FocusAssessmentReviewBo bo) {
        assessmentService.review(id, bo);
        return R.ok();
    }

    /** 作废（未被计划 / 报告引用；status=4 且软删除） */
    @SaCheckPermission("focus:assessment:invalidate")
    @Log(title = "评估管理", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @PostMapping("/{id}/invalidate")
    public R<Void> invalidate(@PathVariable Long id,
                              @Validated @RequestBody FocusAssessmentInvalidateBo bo) {
        assessmentService.invalidate(id, bo);
        return R.ok();
    }

    /** 评估报告数据（仅已完成；儿童脱敏、雷达维度得分、优势关注、专业观察、来源与合规声明） */
    @SaCheckPermission("focus:assessment:query")
    @GetMapping("/{id}/report")
    public R<FocusAssessmentReportVo> report(@PathVariable Long id) {
        return R.ok(assessmentService.queryReport(id));
    }

    /** 复评对比（两次已完成且同框架版本的同儿童评估） */
    @SaCheckPermission("focus:assessment:compare")
    @GetMapping("/compare")
    public R<FocusAssessmentCompareVo> compare(@RequestParam(required = false) Long baseId,
                                               @RequestParam(required = false) Long targetId) {
        return R.ok(assessmentService.compare(baseId, targetId));
    }

    /** 导出评估报告 PDF（水印 + 15 分钟 OSS 预签名链接 + export 审计） */
    @SaCheckPermission("focus:assessment:export")
    @Log(title = "评估报告导出", businessType = BusinessType.EXPORT)
    @GetMapping("/{id}/report/export")
    public R<FocusAssessmentExportVo> exportReport(@PathVariable Long id) {
        return R.ok(assessmentService.exportReport(id));
    }
}
