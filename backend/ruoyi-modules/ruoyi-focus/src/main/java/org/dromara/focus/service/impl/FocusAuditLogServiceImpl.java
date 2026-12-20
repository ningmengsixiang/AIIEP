package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.FocusAuditLog;
import org.dromara.focus.domain.bo.FocusAuditLogBo;
import org.dromara.focus.domain.vo.FocusAuditLogVo;
import org.dromara.focus.mapper.FocusAuditLogMapper;
import org.dromara.focus.service.IFocusAuditLogService;
import org.springframework.stereotype.Service;

/**
 * 审计日志查询服务实现（F1.5 / SDD T04）。租户隔离由多租户拦截器自动追加 tenant_id 条件。
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusAuditLogServiceImpl implements IFocusAuditLogService {

    private final FocusAuditLogMapper baseMapper;

    @Override
    public TableDataInfo<FocusAuditLogVo> queryPageList(FocusAuditLogBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<FocusAuditLog> lqw = buildQueryWrapper(bo);
        lqw.orderByDesc(FocusAuditLog::getOpTime).orderByDesc(FocusAuditLog::getId);
        Page<FocusAuditLogVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public FocusAuditLogVo queryById(Long id) {
        if (id == null) {
            return null;
        }
        return baseMapper.selectVoById(id);
    }

    private LambdaQueryWrapper<FocusAuditLog> buildQueryWrapper(FocusAuditLogBo bo) {
        FocusAuditLogBo q = bo == null ? new FocusAuditLogBo() : bo;
        return Wrappers.<FocusAuditLog>lambdaQuery()
            .eq(StrUtil.isNotBlank(q.getModule()), FocusAuditLog::getModule, q.getModule())
            .eq(StrUtil.isNotBlank(q.getAction()), FocusAuditLog::getAction, q.getAction())
            .eq(StrUtil.isNotBlank(q.getObjType()), FocusAuditLog::getObjType, q.getObjType())
            .eq(StrUtil.isNotBlank(q.getObjId()), FocusAuditLog::getObjId, q.getObjId())
            .like(StrUtil.isNotBlank(q.getObjName()), FocusAuditLog::getObjName, q.getObjName())
            .like(StrUtil.isNotBlank(q.getUserName()), FocusAuditLog::getUserName, q.getUserName())
            .eq(StrUtil.isNotBlank(q.getResult()), FocusAuditLog::getResult, q.getResult())
            .ge(StrUtil.isNotBlank(q.getBeginTime()), FocusAuditLog::getOpTime, q.getBeginTime())
            .le(StrUtil.isNotBlank(q.getEndTime()), FocusAuditLog::getOpTime, q.getEndTime());
    }
}