package org.dromara.focus.service;

import org.dromara.focus.domain.vo.FocusReportExportVo;

import java.util.List;
import java.util.Map;

/**
 * 家长端只读预留接口服务（F10.2 / F5.4 / AC-19 / T23）。
 *
 * <p>仅返回当前登录用户作为团队成员关联的儿童数据，页面立项另排。</p>
 *
 * @author aiep-focus
 */
public interface IFocusParentService {

    List<Map<String, Object>> children();

    Map<String, Object> summary(Long childId);

    Map<String, Object> plans(Long childId);

    List<Map<String, Object>> reports(Long childId);

    FocusReportExportVo exportParentReport(Long childId, Long reportId);

    Map<String, Object> training(Long childId);
}