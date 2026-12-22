package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionCorrectBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.service.TrainingDataAggregator;
import org.dromara.focus.domain.vo.FocusSessionSummaryVo;
import org.dromara.focus.domain.vo.FocusTrainingPeriodSummaryVo;
import org.dromara.focus.domain.vo.FocusSessionVo;
import org.dromara.focus.service.IFocusTrainingSessionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 训练场次管理端接口（F6.1 / F6.3 / AC-14 / AC-20 / SDD T18）。
 *
 * <p>权限：列表 / 汇总 focus:session:list，查看 / 开始 / 完成 / 中止 focus:session:query，
 * 更正申请 focus:session:correct。管理端开始缺省为治疗师旁记（source=2），
 * 数据范围按儿童负责关系过滤。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/session")
public class FocusSessionController extends BaseController {

    private final IFocusTrainingSessionService sessionService;
    private final TrainingDataAggregator trainingDataAggregator;

    /** 训练记录分页列表 */
    @SaCheckPermission("focus:session:list")
    @GetMapping("/list")
    public TableDataInfo<FocusSessionVo> list(@RequestParam(required = false) Long childId,
                                              @RequestParam(required = false) Long planId,
                                              @RequestParam(required = false) Long planItemId,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String source,
                                              @RequestParam(required = false) String offlineFlag,
                                              @RequestParam(required = false) String from,
                                              @RequestParam(required = false) String to,
                                              @RequestParam(required = false) String keyword,
                                              PageQuery pageQuery) {
        return sessionService.queryPageList(childId, planId, planItemId, status, source, offlineFlag,
            from, to, keyword, pageQuery);
    }

    /** 训练汇总（次数、时长、出勤率、维度占比） */
    @SaCheckPermission("focus:session:list")
    @GetMapping("/summary")
    public R<FocusSessionSummaryVo> summary(@RequestParam Long childId,
                                            @RequestParam(required = false) String from,
                                            @RequestParam(required = false) String to) {
        return R.ok(sessionService.summary(childId, from, to));
    }

    /** 训练周 / 月聚合（次数、时长、出勤率、维度占比、目标进度） */
    @SaCheckPermission("focus:session:list")
    @GetMapping("/period-summary")
    public R<FocusTrainingPeriodSummaryVo> periodSummary(@RequestParam Long childId,
                                                         @RequestParam String periodType,
                                                         @RequestParam(required = false) String anchor) {
        return R.ok(trainingDataAggregator.periodSummary(childId, periodType, anchor));
    }

    /** 场次详情（含更正申请留痕） */
    @SaCheckPermission("focus:session:query")
    @GetMapping("/{id}")
    public R<FocusSessionVo> detail(@PathVariable Long id) {
        return R.ok(sessionService.queryDetail(id));
    }

    /** 开始场次（管理端旁记 / 补录；同 sessionId 幂等） */
    @SaCheckPermission("focus:session:query")
    @Log(title = "训练场次", businessType = BusinessType.INSERT)
    @PostMapping("/start")
    public R<FocusSessionVo> start(@Validated @RequestBody FocusSessionStartBo bo) {
        return R.ok(sessionService.startSession(bo));
    }

    /** 完成场次（0→1，指标 + 时长上限截断） */
    @SaCheckPermission("focus:session:query")
    @Log(title = "训练场次", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/finish")
    public R<FocusSessionVo> finish(@PathVariable Long id,
                                    @Validated @RequestBody(required = false) FocusSessionFinishBo bo) {
        return R.ok(sessionService.finishSession(id, bo));
    }

    /** 中止场次（0→2，原因 + 已发生时长） */
    @SaCheckPermission("focus:session:query")
    @Log(title = "训练场次", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/abort")
    public R<FocusSessionVo> abort(@PathVariable Long id,
                                   @Validated @RequestBody FocusSessionAbortBo bo) {
        return R.ok(sessionService.abortSession(id, bo));
    }

    /** 提交更正申请（留痕，不覆盖原值） */
    @SaCheckPermission("focus:session:correct")
    @Log(title = "训练场次", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/correct")
    public R<FocusSessionVo> correct(@PathVariable Long id,
                                     @Validated @RequestBody FocusSessionCorrectBo bo) {
        return R.ok(sessionService.correctSession(id, bo));
    }
}