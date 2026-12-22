package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusEvalRefBo;
import org.dromara.focus.domain.bo.FocusEvalRefCreateBo;
import org.dromara.focus.domain.bo.FocusEvalRefReassessmentBo;
import org.dromara.focus.domain.vo.FocusEvalReassessmentVo;
import org.dromara.focus.domain.vo.FocusEvalReferenceVo;
import org.dromara.focus.service.IFocusEvalRefService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 评估复用引用管理端接口（F19.4 / AC-39 / T28） */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/eval/ref")
public class FocusEvalRefController extends BaseController {

    private final IFocusEvalRefService evalRefService;

    @SaCheckPermission(value = {"focus:shareGrant:query", "focus:evalRef:query"}, mode = SaMode.OR)
    @GetMapping("/list")
    public TableDataInfo<FocusEvalReferenceVo> list(FocusEvalRefBo bo, PageQuery pageQuery) {
        return evalRefService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:evalRef:add")
    @Log(title = "评估复用引用", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusEvalReferenceVo> add(@Valid @RequestBody FocusEvalRefCreateBo bo) {
        return R.ok(evalRefService.add(bo));
    }

    @SaCheckPermission("focus:evalRef:reassessment")
    @Log(title = "基于评估复用发起复评", businessType = BusinessType.INSERT)
    @PostMapping("/{id}/reassessment")
    public R<FocusEvalReassessmentVo> reassessment(@PathVariable Long id,
                                                   @RequestBody(required = false) FocusEvalRefReassessmentBo bo) {
        return R.ok(evalRefService.reassessment(id, bo));
    }
}
