package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusDtxDialogService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/** 管理端 AI 对话抽检（20125 / T40）：默认安全标记优先；详情仅脱敏摘要；标记合格/需整改写 AiGenerationLog。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/dtx/review")
public class FocusDtxReviewController extends BaseController {

    private final IFocusDtxDialogService dialogService;

    @SaCheckPermission("focus:dtxReview:query")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String safetyFlag,
                                                   @RequestParam(required = false) String reviewedFlag,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String safetyFirst,
                                                   PageQuery pageQuery) {
        Map<String, Object> q = new HashMap<>();
        if (safetyFlag != null) q.put("safetyFlag", safetyFlag);
        if (reviewedFlag != null) q.put("reviewedFlag", reviewedFlag);
        if (keyword != null) q.put("keyword", keyword);
        if (safetyFirst != null) q.put("safetyFirst", safetyFirst);
        return dialogService.reviewPage(q, pageQuery);
    }

    @SaCheckPermission("focus:dtxReview:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(dialogService.reviewDetail(id));
    }

    @SaCheckPermission("focus:dtxReview:mark")
    @PostMapping("/{id}/mark")
    public R<Map<String, Object>> mark(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(dialogService.markReview(id, body));
    }
}
