package org.dromara.focus.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusAuditLog;
import org.dromara.focus.domain.vo.FocusAuditLogVo;

/**
 * 审计日志 Mapper（只写表；查询仅用于机构管理员审计页）
 *
 * @author aiep-focus
 */
public interface FocusAuditLogMapper extends BaseMapperPlus<FocusAuditLog, FocusAuditLogVo> {
}