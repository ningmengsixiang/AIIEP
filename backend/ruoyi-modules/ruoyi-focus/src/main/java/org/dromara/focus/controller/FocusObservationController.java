package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusObservationBo;
import org.dromara.focus.domain.vo.FocusObservationVo;
import org.dromara.focus.service.IFocusObservationService;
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

/**
 * 观察记录管理端接口（F7.2 / R01 / SDD T20）。
 *
 * <p>权限：列表 / 详情 focus:observation:list，新增 focus:observation:add，
 * 修改 focus:observation:edit，删除 focus:observation:remove（软删并记录原因）。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/observation")
public class FocusObservationController extends BaseController {

    private final IFocusObservationService observationService;

    /** 观察记录分页列表 */
    @SaCheckPermission("focus:observation:list")
    @GetMapping("/list")
    public TableDataInfo<FocusObservationVo> list(@RequestParam(required = false) Long childId,
                                                  @RequestParam(required = false) String scene,
                                                  @RequestParam(required = false) String tag,
                                                  @RequestParam(required = false) String from,
                                                  @RequestParam(required = false) String to,
                                                  @RequestParam(required = false) String keyword,
                                                  PageQuery pageQuery) {
        return observationService.queryPageList(childId, scene, tag, from, to, keyword, pageQuery);
    }

    /** 观察记录详情 */
    @SaCheckPermission("focus:observation:list")
    @GetMapping("/{id}")
    public R<FocusObservationVo> detail(@PathVariable Long id) {
        return R.ok(observationService.queryDetail(id));
    }

    /** 新增观察记录 */
    @SaCheckPermission("focus:observation:add")
    @Log(title = "观察记录", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusObservationVo> add(@RequestBody FocusObservationBo bo) {
        return R.ok(observationService.add(bo));
    }

    /** 修改观察记录（仅本人 24 小时内） */
    @SaCheckPermission("focus:observation:edit")
    @Log(title = "观察记录", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<FocusObservationVo> edit(@PathVariable Long id,
                                      @RequestBody FocusObservationBo bo) {
        return R.ok(observationService.update(id, bo));
    }

    /** 软删观察记录（必须填写删除原因） */
    @SaCheckPermission("focus:observation:remove")
    @Log(title = "观察记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id,
                          @RequestParam(required = false) String reason) {
        observationService.remove(id, reason);
        return R.ok();
    }
}