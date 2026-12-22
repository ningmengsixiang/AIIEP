package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusServiceLogBo;
import org.dromara.focus.domain.vo.FocusServiceLogVo;
import org.dromara.focus.domain.vo.FocusServiceSummaryVo;

/**
 * 救助服务记录服务（F9.2 / T23）。
 *
 * @author aiep-focus
 */
public interface IFocusServiceLogService {

    TableDataInfo<FocusServiceLogVo> queryPageList(FocusServiceLogBo bo, PageQuery pageQuery);

    FocusServiceLogVo queryById(Long id);

    Long add(FocusServiceLogBo bo);

    void edit(FocusServiceLogBo bo);

    FocusServiceLogVo confirm(Long id);

    FocusServiceSummaryVo querySummary(Long rescueId, String period);
}