package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;
import org.dromara.focus.service.IFocusChildApiService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 儿童端接口（/focus/child-api，F3.11 / F6.9 / R18，SDD 儿童端接口）。
 *
 * <p>只服务当前登录操作人负责儿童的已安排评估与生效训练任务；除 /me 登录即可外，
 * 其余接口要求 focus:workbench:view（教师 / 治疗师默认拥有）。
 * 训练开始 / 离线同步由业务幂等键（sessionId）保证重复请求成功，不使用 RepeatSubmit 拦截。</p>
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

    /** 待开始任务（评估 0/1 + 生效训练计划项，当前操作人负责儿童、同意有效） */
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

    // ==================== 训练接口（T18） ====================

    /** 训练准备页（关卡、目标说明、时长、成人陪同提示） */
    @SaCheckPermission("focus:workbench:view")
    @GetMapping("/train/{planItemId}")
    public R<FocusChildTrainDetailVo> trainDetail(@PathVariable Long planItemId) {
        return R.ok(childApiService.trainDetail(planItemId));
    }

    /** 开始训练场次（sessionId 幂等；严格负责关系） */
    @SaCheckPermission("focus:workbench:view")
    @Log(title = "儿童端训练执行", businessType = BusinessType.INSERT)
    @PostMapping("/session/start")
    public R<FocusSessionVo> startSession(@Validated @RequestBody FocusSessionStartBo bo) {
        return R.ok(childApiService.startSession(bo));
    }

    /** 完成训练场次（0→1，指标 + 时长上限截断） */
    @SaCheckPermission("focus:workbench:view")
    @Log(title = "儿童端训练执行", businessType = BusinessType.UPDATE)
    @PostMapping("/session/{sessionId}/finish")
    public R<FocusSessionVo> finishSession(@PathVariable String sessionId,
                                           @Validated @RequestBody(required = false) FocusSessionFinishBo bo) {
        return R.ok(childApiService.finishSession(sessionId, bo));
    }

    /** 中止训练场次（0→2，原因 + 已发生时长） */
    @SaCheckPermission("focus:workbench:view")
    @Log(title = "儿童端训练执行", businessType = BusinessType.UPDATE)
    @PostMapping("/session/{sessionId}/abort")
    public R<FocusSessionVo> abortSession(@PathVariable String sessionId,
                                          @Validated @RequestBody FocusSessionAbortBo bo) {
        return R.ok(childApiService.abortSession(sessionId, bo));
    }

    /** 离线场次批量补传（按 session_id 幂等，返回逐条 created / duplicated） */
    @SaCheckPermission("focus:workbench:view")
    @Log(title = "儿童端离线补传", businessType = BusinessType.INSERT)
    @PostMapping("/session/sync")
    public R<List<FocusSessionSyncResultVo>> syncSessions(@Validated @RequestBody FocusChildSessionSyncBo bo) {
        return R.ok(childApiService.syncSessions(bo));
    }
}