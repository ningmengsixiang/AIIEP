package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusAiLogBo;
import org.dromara.focus.domain.bo.FocusAiPlanSuggestBo;
import org.dromara.focus.domain.bo.FocusAiQaBo;
import org.dromara.focus.domain.bo.FocusAiReportSuggestBo;
import org.dromara.focus.domain.vo.FocusAiConfigVo;
import org.dromara.focus.domain.vo.FocusAiLogVo;
import org.dromara.focus.domain.vo.FocusAiPlanSuggestVo;
import org.dromara.focus.domain.vo.FocusAiQaVo;
import org.dromara.focus.domain.vo.FocusAiReportSuggestVo;
import org.dromara.focus.service.IFocusAiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 辅助与留痕接口（F13.* / T23）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/ai")
public class FocusAiController {

    private final IFocusAiService aiService;

    @SaCheckPermission("focus:ai:use")
    @GetMapping("/config")
    public R<FocusAiConfigVo> config() {
        return R.ok(aiService.config());
    }

    @SaCheckPermission("focus:ai:use")
    @Log(title = "AI 计划建议", businessType = BusinessType.OTHER)
    @PostMapping("/plan-suggest")
    public R<FocusAiPlanSuggestVo> planSuggest(@RequestBody FocusAiPlanSuggestBo bo) {
        return R.ok(aiService.planSuggest(bo));
    }

    @SaCheckPermission("focus:ai:use")
    @Log(title = "AI 报告解读", businessType = BusinessType.OTHER)
    @PostMapping("/report-suggest")
    public R<FocusAiReportSuggestVo> reportSuggest(@RequestBody FocusAiReportSuggestBo bo) {
        return R.ok(aiService.reportSuggest(bo));
    }

    @SaCheckPermission("focus:ai:use")
    @Log(title = "AI 政策问答", businessType = BusinessType.OTHER)
    @PostMapping("/qa")
    public R<FocusAiQaVo> qa(@RequestBody FocusAiQaBo bo) {
        return R.ok(aiService.qa(bo));
    }

    @SaCheckPermission("focus:ai:log")
    @GetMapping("/log/list")
    public TableDataInfo<FocusAiLogVo> logList(FocusAiLogBo bo, PageQuery pageQuery) {
        return aiService.queryLogPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:ai:log")
    @GetMapping("/log/{id}")
    public R<FocusAiLogVo> logDetail(@PathVariable Long id) {
        return R.ok(aiService.queryLogById(id));
    }

    @SaCheckPermission("focus:ai:use")
    @Log(title = "AI 使用记录采纳", businessType = BusinessType.UPDATE)
    @PostMapping("/log/{id}/adopt")
    public R<FocusAiLogVo> adopt(@PathVariable Long id) {
        return R.ok(aiService.adopt(id));
    }
}