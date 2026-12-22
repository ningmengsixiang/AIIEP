package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusShareGrantActionBo;
import org.dromara.focus.domain.bo.FocusShareGrantBo;
import org.dromara.focus.domain.vo.FocusDataAccessLogVo;
import org.dromara.focus.domain.vo.FocusShareGrantDetailVo;
import org.dromara.focus.domain.vo.FocusShareGrantVo;

import java.util.List;

/** 跨机构共享授权（F19.4 / AC-38 / T28） */
public interface IFocusShareGrantService {
    TableDataInfo<FocusShareGrantVo> queryPageList(FocusShareGrantBo bo, PageQuery pageQuery);
    FocusShareGrantDetailVo queryDetail(Long id);
    FocusShareGrantVo confirmReceive(Long id, String note);
    FocusShareGrantVo renew(Long id, FocusShareGrantActionBo bo);
    FocusShareGrantVo revoke(Long id, FocusShareGrantActionBo bo);
    List<FocusDataAccessLogVo> accessLogs(Long id);
    /** 记录共享数据访问留痕（供评估复用等服务调用） */
    void recordAccess(Long grantId, String scopeKey, String desc);
    /** 定时任务：有效授权到期置为已过期并失效评估引用 */
    int expireOverdue();
}
