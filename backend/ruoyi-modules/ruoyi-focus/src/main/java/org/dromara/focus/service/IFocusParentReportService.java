package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusParentSignBo;
import org.dromara.focus.domain.vo.FocusParentPlanVo;
import org.dromara.focus.domain.vo.FocusParentReportVo;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 家长端报告 / 计划查看与签字、家庭周摘要（T34 / F17.6 / F17.9） */
public interface IFocusParentReportService {
    List<FocusParentReportVo> reports(Long guardianId, Long childId);
    FocusParentReportVo reportDetail(Long guardianId, Long reportId);
    FocusParentReportVo signReport(Long guardianId, Long reportId, FocusParentSignBo bo);
    List<FocusParentPlanVo> plans(Long guardianId, Long childId);
    FocusParentPlanVo planDetail(Long guardianId, Long planId);
    FocusParentPlanVo signPlan(Long guardianId, Long planId, FocusParentSignBo bo);
    Map<String, Object> familySummary(Long guardianId, Long childId, LocalDate weekStart);
    Map<String, Object> notifyMeta(Long guardianId);
}
