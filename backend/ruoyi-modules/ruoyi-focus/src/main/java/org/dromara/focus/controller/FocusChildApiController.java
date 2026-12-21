package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
import org.dromara.focus.service.IFocusChildApiService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 儿童端接口（/focus/child-api，F3.11 / F6.9 / R18，SDD 儿童端接口）
 *
 * <p>只服务当前登录操作人负责儿童的已安排评估任务；除 /me 登录即可外，
 * 其余接口要求 focus:workbench:view（教师 / 治疗师默认拥有）。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/child-api")
public class FocusChildApiController extends BaseController {

    private final IFocusChildApiService childApiService;

    /** 当前操作人、租户与儿童端开关（登录即可） */
    @GetMapping("/me")
    public R<FocusChildMeVo> me() {
        return R.ok(childApiService.me());
    }

    /** 待开始评估任务（当前操作人负责儿童、状态 0/1、同意有效） */
    @SaCheckPermission("focus:workbench:view")
    @GetMapping("/tasks")
    public R<FocusChildTasksVo> tasks() {
        return R.ok(childApiService.tasks());
    }

    /** 评估任务详情（任务卡片、指导语、已有记录） */
    @SaCheckPermission("focus:workbench:view")
    @GetMapping("/assess/{id}")
    public R<FocusChildAssessDetailVo> assessDetail(@PathVariable Long id) {
        return R.ok(childApiService.assessDetail(id));
    }

    /** 儿童端记录一项表现（复用 recordItem，固定 itemKey=child:{taskId}、来源=2） */
    @SaCheckPermission("focus:workbench:view")
    @Log(title = "儿童端评估执行", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/assess/{id}/item")
    public R<FocusAssessmentItemVo> recordItem(@PathVariable Long id,
                                               @Validated @RequestBody FocusChildAssessmentItemBo bo) {
        return R.ok(childApiService.recordItem(id, bo));
    }
}
