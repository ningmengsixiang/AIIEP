package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusDataGrantBo;
import org.dromara.focus.domain.bo.FocusDataGrantCreateBo;
import org.dromara.focus.domain.bo.FocusDataGrantRevokeBo;
import org.dromara.focus.domain.vo.FocusDataGrantVo;
import org.dromara.focus.domain.vo.FocusGrantReadVo;

/**
 * 跨机构只读授权服务（F0.4 / DS11 / AC-13 / T08）
 *
 * @author aiep-focus
 */
public interface IFocusDataGrantService {

    /** 授权方：本机构发出的授权列表 */
    TableDataInfo<FocusDataGrantVo> querySentPageList(FocusDataGrantBo bo, PageQuery pageQuery);

    /** 接收方：本机构收到的有效授权列表 */
    TableDataInfo<FocusDataGrantVo> queryReceivedPageList(FocusDataGrantBo bo, PageQuery pageQuery);

    /** 创建授权（仅授权方机构管理员；校验向转介机构共享同意位 4） */
    Long create(FocusDataGrantCreateBo bo);

    /** 撤销授权（立即生效） */
    void revoke(Long id, FocusDataGrantRevokeBo bo);

    /** 跨租户只读入口（唯一放行点，写 read_cross 审计） */
    FocusGrantReadVo read(Long childId, Integer scope);

    /** 到期任务：status=1 且 expire_time < now → 3，写审计；返回处理条数 */
    int expireOverdue();
}