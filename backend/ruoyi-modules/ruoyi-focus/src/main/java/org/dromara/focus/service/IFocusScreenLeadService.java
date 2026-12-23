package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;

import java.util.List;
import java.util.Map;

/** 机构筛查线索（F14.7 / T37）：自动/手动分配、状态推进、转建档、关闭与 7 天内重复线索重开。 */
public interface IFocusScreenLeadService {

    Long createLeadFromReferral(Map<String, Object> referral, Map<String, Object> screenRecord, Long grantId);

    TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery);

    Map<String, Object> detail(Long leadId);

    Map<String, Object> assign(Long leadId, Map<String, Object> body);

    Map<String, Object> move(Long leadId, Map<String, Object> body);

    Map<String, Object> convert(Long leadId, Map<String, Object> body);

    Map<String, Object> close(Long leadId, Map<String, Object> body);

    Map<String, Object> reopen(Long leadId, Map<String, Object> body);

    Map<String, Object> stats();

    List<Map<String, Object>> ownerOptions();
}
