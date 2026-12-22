package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.domain.bo.FocusFamilyObservationBo;
import org.dromara.focus.domain.vo.FocusFamilyObservationVo;
import org.dromara.focus.domain.vo.FocusParentGuidanceVo;
import org.dromara.focus.service.IFocusFamilySupportService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 家长端 H5 指导库与家庭观察接口（/api/parent，T33）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/parent")
public class FocusParentLibraryController extends BaseController {

    private final IFocusFamilySupportService supportService;

    @GetMapping("/library")
    public R<Map<String, Object>> library(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                          @RequestParam(required = false) String dimension,
                                          @RequestParam(required = false) Integer age,
                                          @RequestParam(required = false) String scene,
                                          @RequestParam(required = false) String keyword,
                                          PageQuery pageQuery) {
        return R.ok(supportService.parentLibrary(guardianId, dimension, age, scene, keyword, pageQuery));
    }

    @GetMapping("/library/{id}")
    public R<FocusParentGuidanceVo> libraryDetail(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(supportService.parentLibraryDetail(guardianId, id));
    }

    @GetMapping("/family-observations")
    public R<List<FocusFamilyObservationVo>> observations(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam(required = false) Long childId) {
        return R.ok(supportService.parentObservations(guardianId, childId));
    }

    @PostMapping("/family-observations")
    public R<FocusFamilyObservationVo> submitObservation(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @Validated @RequestBody FocusFamilyObservationBo bo) {
        return R.ok(supportService.parentSubmitObservation(guardianId, bo));
    }
}
