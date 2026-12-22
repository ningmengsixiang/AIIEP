package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.vo.FocusGuardianGrantViewVo;
import org.dromara.focus.domain.vo.FocusTimelineVo;
import org.dromara.focus.service.IFocusTimelineService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 儿童 360 时间轴与家长授权中心管理侧只读接口（F19.2 / F19.9 / AC-62 / AC-69 / T30）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/lifecycle")
public class FocusTimelineController extends BaseController {

    private final IFocusTimelineService timelineService;

    /** 360 时间轴：9 类事件 UNION，支持 types（逗号分隔，兼容 dtx/share/school 等别名）与时间范围筛选 */
    @SaCheckPermission("focus:timeline:query")
    @GetMapping("/timeline/{childId}")
    public R<FocusTimelineVo> timeline(@PathVariable Long childId,
                                       @RequestParam(required = false) String types,
                                       @RequestParam(required = false) String type,
                                       @RequestParam(required = false) String beginTime,
                                       @RequestParam(required = false) String endTime) {
        String rawTypes = types != null && !types.isBlank() ? types : type;
        return R.ok(timelineService.queryTimeline(childId, rawTypes, beginTime, endTime));
    }

    /** 时间轴关联审计摘要（操作审计 + 共享访问日志，操作人脱敏；只读） */
    @SaCheckPermission("focus:timeline:query")
    @GetMapping("/timeline/{childId}/audit")
    public R<Map<String, Object>> timelineAudit(@PathVariable Long childId,
                                               @RequestParam(required = false) Integer limit) {
        return R.ok(timelineService.queryChildAudit(childId, limit));
    }

    /** 家长授权中心管理侧只读视图：授权范围 / 期限 / 剩余天数 / 最近访问 / 撤回续期留痕 */
    @SaCheckPermission("focus:timeline:query")
    @GetMapping("/guardian-grants/{childId}")
    public R<FocusGuardianGrantViewVo> guardianGrants(@PathVariable Long childId) {
        return R.ok(timelineService.queryGuardianGrants(childId));
    }
}