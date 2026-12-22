package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusRescueAuditBo;
import org.dromara.focus.domain.bo.FocusRescueRecordBo;
import org.dromara.focus.domain.vo.FocusRescueRecordVo;

/**
 * 救助对象服务（F9.1 / T23）。
 *
 * @author aiep-focus
 */
public interface IFocusRescueService {

    TableDataInfo<FocusRescueRecordVo> queryPageList(FocusRescueRecordBo bo, PageQuery pageQuery);

    FocusRescueRecordVo queryById(Long id);

    Long add(FocusRescueRecordBo bo);

    void edit(FocusRescueRecordBo bo);

    FocusRescueRecordVo audit(Long id, FocusRescueAuditBo bo);

    /** 将已过有效期的救助记录置为已到期（幂等，返回本次更新数） */
    int refreshExpired(String tenantId);
}