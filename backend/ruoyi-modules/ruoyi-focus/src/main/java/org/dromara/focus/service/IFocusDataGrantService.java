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

    /** 创建授权（v1.0 已只读：保留入口并返回迁移提示，新业务请使用 2.0 共享授权 /focus/share/grant） */
    Long create(FocusDataGrantCreateBo bo);

    /** 撤销授权（v1.0 已只读：保留入口并返回迁移提示） */
    void revoke(Long id, FocusDataGrantRevokeBo bo);

    /** 跨租户只读入口（唯一放行点，写 read_cross 审计；旧数据只读兼容） */
    FocusGrantReadVo read(Long childId, Integer scope);

    /** 旧到期任务处理（S8 起旧任务执行器已下线，仅保留方法兼容历史调用与测试） */
    @Deprecated
    int expireOverdue();
}