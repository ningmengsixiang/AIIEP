package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusAuditLogBo;
import org.dromara.focus.domain.vo.FocusAuditLogVo;

/**
 * 审计日志查询服务（F1.5 / SDD T04；只读，不提供删除与修改）
 *
 * @author aiep-focus
 */
public interface IFocusAuditLogService {

    /** 分页查询当前租户审计日志 */
    TableDataInfo<FocusAuditLogVo> queryPageList(FocusAuditLogBo bo, PageQuery pageQuery);

    /** 按 ID 查询审计详情（含前后 JSON） */
    FocusAuditLogVo queryById(Long id);
}