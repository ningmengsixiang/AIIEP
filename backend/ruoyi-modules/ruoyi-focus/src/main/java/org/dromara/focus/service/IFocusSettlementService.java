package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusSettlementBo;
import org.dromara.focus.domain.vo.FocusSettlementVo;

/**
 * 月度救助结算服务（F9.3 / T23）。
 *
 * @author aiep-focus
 */
public interface IFocusSettlementService {

    TableDataInfo<FocusSettlementVo> queryPageList(FocusSettlementBo bo, PageQuery pageQuery);

    FocusSettlementVo queryById(Long id);

    Long generate(FocusSettlementBo bo);

    FocusSettlementVo confirm(Long id);
}