package org.dromara.focus.service;

import org.dromara.focus.domain.vo.FocusDashboardOrgVo;
import org.dromara.focus.domain.vo.FocusDashboardWorkloadVo;

/**
 * 数据看板服务（F11.1 / F11.2 / T23）。
 *
 * @author aiep-focus
 */
public interface IFocusDashboardService {

    FocusDashboardOrgVo org();

    FocusDashboardWorkloadVo workload(String from, String to, Long userId);
}