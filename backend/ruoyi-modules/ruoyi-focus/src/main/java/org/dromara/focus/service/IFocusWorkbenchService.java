package org.dromara.focus.service;

import org.dromara.focus.domain.vo.FocusWorkbenchSummaryVo;

/**
 * 角色工作台聚合服务（F1.7 / T09）
 *
 * @author aiep-focus
 */
public interface IFocusWorkbenchService {

    /**
     * 按当前登录角色与儿童数据范围聚合待办与到期提醒（实时查询）。
     *
     * @return 工作台摘要
     */
    FocusWorkbenchSummaryVo summary();
}