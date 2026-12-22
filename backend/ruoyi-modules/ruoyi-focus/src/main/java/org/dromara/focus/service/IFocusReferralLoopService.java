package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusReferralLoopActionBo;
import org.dromara.focus.domain.bo.FocusReferralLoopBo;
import org.dromara.focus.domain.bo.FocusReferralLoopCreateBo;
import org.dromara.focus.domain.vo.FocusReferralLoopDetailVo;
import org.dromara.focus.domain.vo.FocusReferralLoopTimelineVo;
import org.dromara.focus.domain.vo.FocusReferralLoopVo;

/** 跨机构转介闭环（F19.3 / T27） */
public interface IFocusReferralLoopService {

    TableDataInfo<FocusReferralLoopVo> queryPageList(FocusReferralLoopBo bo, PageQuery pageQuery);

    FocusReferralLoopDetailVo queryDetail(Long id);

    FocusReferralLoopTimelineVo create(FocusReferralLoopCreateBo bo);

    FocusReferralLoopTimelineVo submit(Long id, String note);

    FocusReferralLoopTimelineVo confirmParent(Long id, String note);

    FocusReferralLoopTimelineVo withdraw(Long id, String reason);

    FocusReferralLoopTimelineVo resend(Long id, String note);

    FocusReferralLoopTimelineVo accept(Long id, String note);

    FocusReferralLoopTimelineVo reject(Long id, String reason);

    FocusReferralLoopTimelineVo start(Long id, String note);

    FocusReferralLoopTimelineVo complete(Long id, String note);

    FocusReferralLoopTimelineVo close(Long id, FocusReferralLoopActionBo bo);

    /** 定时任务：到期前 24 小时提醒 + 待家长确认 / 待接收超时关闭；返回关闭条数 */
    int expireOverdue();
}
