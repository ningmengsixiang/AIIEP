package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusFamilyObservationReviewBo;
import org.dromara.focus.domain.vo.FocusFamilyObservationVo;
import org.dromara.focus.service.IFocusFamilySupportService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端家庭观察记录（20134，F17.5 / T33）。
 *
 * <p>仅可查看家长原始提交并复核 / 退回，不改家长原文；镜像观察记录只读。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/family/observation")
public class FocusFamilyObservationController extends BaseController {

    private final IFocusFamilySupportService supportService;

    @SaCheckPermission("focus:familyObs:query")
    @GetMapping("/list")
    public TableDataInfo<FocusFamilyObservationVo> list(@RequestParam(required = false) Long childId,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(required = false) String scene,
                                                        @RequestParam(required = false) String keyword,
                                                        PageQuery pageQuery) {
        return supportService.familyObsList(childId, status, scene, keyword, pageQuery);
    }

    @SaCheckPermission("focus:familyObs:query")
    @GetMapping("/{id}")
    public R<FocusFamilyObservationVo> detail(@PathVariable Long id) {
        return R.ok(supportService.familyObsDetail(id));
    }

    @SaCheckPermission("focus:familyObs:review")
    @Log(title = "家庭观察复核", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/review")
    public R<FocusFamilyObservationVo> review(@PathVariable Long id,
                                              @Validated @RequestBody FocusFamilyObservationReviewBo bo) {
        return R.ok(supportService.familyObsReview(id, bo));
    }
}
