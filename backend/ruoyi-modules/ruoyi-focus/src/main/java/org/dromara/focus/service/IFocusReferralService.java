package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusReferralBo;
import org.dromara.focus.domain.bo.FocusReferralCancelBo;
import org.dromara.focus.domain.bo.FocusReferralCompleteBo;
import org.dromara.focus.domain.bo.FocusReferralSaveBo;
import org.dromara.focus.domain.vo.FocusReferralVo;

/**
 * 转介与安置服务（F2.4 / T08）
 *
 * @author aiep-focus
 */
public interface IFocusReferralService {

    TableDataInfo<FocusReferralVo> queryPageList(FocusReferralBo bo, PageQuery pageQuery);

    Long add(FocusReferralSaveBo bo);

    void edit(FocusReferralSaveBo bo);

    /** 完成转介；转出且 createGrant=true 时同事务创建跨机构只读授权，返回授权ID（未创建返回 null） */
    Long complete(Long id, FocusReferralCompleteBo bo);

    void cancel(Long id, FocusReferralCancelBo bo);
}