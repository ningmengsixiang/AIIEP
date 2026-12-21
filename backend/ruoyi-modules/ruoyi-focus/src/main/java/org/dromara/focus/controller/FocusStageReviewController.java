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
import org.dromara.focus.domain.bo.FocusStageReviewAuditBo;
import org.dromara.focus.domain.bo.FocusStageReviewBo;
import org.dromara.focus.domain.bo.FocusStageReviewCreateBo;
import org.dromara.focus.domain.bo.FocusStageReviewInvalidateBo;
import org.dromara.focus.domain.bo.FocusStageReviewRateBo;
import org.dromara.focus.domain.bo.FocusStageReviewReviseBo;
import org.dromara.focus.domain.bo.FocusStageReviewSubmitBo;
import org.dromara.focus.domain.vo.FocusStageReviewDetailVo;
import org.dromara.focus.domain.vo.FocusStageReviewVo;
import org.dromara.focus.service.IFocusStageReviewService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 阶段评量接口（F4.8 / UC-17，SDD 4.4 T15；含 AC-09 一键带入修订）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/stage-review")
public class FocusStageReviewController extends BaseController {

    private final IFocusStageReviewService reviewService;

    /** 阶段评量分页列表（按儿童数据范围过滤） */
    @SaCheckPermission("focus:stageReview:list")
    @GetMapping("/list")
    public TableDataInfo<FocusStageReviewVo> list(FocusStageReviewBo bo, PageQuery pageQuery) {
        return reviewService.queryPageList(bo, pageQuery);
    }

    /** 阶段评量详情（主表 + 评量项快照 + 训练参考） */
    @SaCheckPermission("focus:stageReview:list")
    @GetMapping("/{id}")
    public R<FocusStageReviewDetailVo> detail(@PathVariable Long id) {
        return R.ok(reviewService.queryDetail(id));
    }

    /** 为计划当前版本创建评量表并快照短期目标（同版本重复 40905） */
    @SaCheckPermission("focus:stageReview:create")
    @Log(title = "阶段评量", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/create")
    public R<Long> create(@Validated @RequestBody FocusStageReviewCreateBo bo) {
        return R.ok(reviewService.create(bo));
    }

    /** 逐条评分（仅待评可写；达成程度无默认值；评量项不可增删） */
    @SaCheckPermission("focus:stageReview:rate")
    @Log(title = "阶段评量", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{id}/item")
    public R<Void> rate(@PathVariable Long id, @Validated @RequestBody FocusStageReviewRateBo bo) {
        reviewService.rate(id, bo);
        return R.ok();
    }

    /** 提交复核（全部评量项已选择达成程度） */
    @SaCheckPermission("focus:stageReview:submit")
    @Log(title = "阶段评量", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id,
                          @Validated @RequestBody(required = false) FocusStageReviewSubmitBo bo) {
        reviewService.submit(id, bo == null ? new FocusStageReviewSubmitBo() : bo);
        return R.ok();
    }

    /** 复核（通过计算达成率参考值、联动目标状态并发布事件；退回需填意见） */
    @SaCheckPermission("focus:stageReview:audit")
    @Log(title = "阶段评量", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/audit")
    public R<Void> audit(@PathVariable Long id, @Validated @RequestBody FocusStageReviewAuditBo bo) {
        reviewService.audit(id, bo);
        return R.ok();
    }

    /** 作废评量（仅待评 / 待复核可作废） */
    @SaCheckPermission("focus:stageReview:audit")
    @Log(title = "阶段评量", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/invalidate")
    public R<Void> invalidate(@PathVariable Long id,
                              @Validated @RequestBody(required = false) FocusStageReviewInvalidateBo bo) {
        reviewService.invalidate(id, bo == null ? new FocusStageReviewInvalidateBo() : bo);
        return R.ok();
    }

    /** 一键带入修订（仅已确认评量；生成 vN+1 计划草稿并带入调整建议，返回新草稿ID） */
    @SaCheckPermission("focus:plan:revise")
    @Log(title = "阶段评量", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/revise")
    public R<Long> revise(@PathVariable Long id,
                          @Validated @RequestBody(required = false) FocusStageReviewReviseBo bo) {
        return R.ok(reviewService.revisePlan(id, bo == null ? new FocusStageReviewReviseBo() : bo));
    }
}