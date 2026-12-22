package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusConsentBo;
import org.dromara.focus.domain.bo.FocusConsentSignBo;
import org.dromara.focus.domain.bo.FocusConsentWithdrawBo;
import org.dromara.focus.domain.vo.FocusConsentValidVo;
import org.dromara.focus.domain.vo.FocusConsentVo;

/**
 * 知情同意服务接口（F2.2 / T07）
 *
 * @author aiep-focus
 */
public interface IFocusConsentService {

    /** 同意记录分页列表（按数据范围过滤） */
    TableDataInfo<FocusConsentVo> queryPageList(FocusConsentBo bo, PageQuery pageQuery);

    /** 签署同意：旧的有效同意置为已变更，生成 consent_no，发布 ConsentSignedEvent 同步儿童 consent_status */
    Long sign(FocusConsentSignBo bo);

    /**
     * 撤回同意（立即生效）：
     * <ul>
     *   <li>scopeBit 为空 → 整条撤回（status=2），发布 ConsentWithdrawnEvent 同步儿童 consent_status；</li>
     *   <li>scopeBit 非空 → 单项撤回（移除 scope 掩码该位，记录追加到 scope_withdraw_json），
     *   剩余位仍有效；全部撤回完则整条置 status=2；发布 ConsentScopeWithdrawnEvent 按位联动停采 / 停用 / 删视频 / 停任务。</li>
     * </ul>
     */
    void withdraw(Long id, FocusConsentWithdrawBo bo);

    /** 当前有效同意（含 scope 位；无有效同意返回 null） */
    FocusConsentValidVo queryValid(Long childId);

    /** 采集前置校验（调用 ConsentGuard）：通过返回有效同意，未签署 40301 / 未勾选该范围位 40302 */
    FocusConsentValidVo checkConsent(Long childId, Integer scope);

    /**
     * 到期任务处理：所有租户中 status='1' 且 expire_date < 今天的记录置为已过期(status='3')，
     * 发布 ConsentExpiredEvent 同步儿童 consent_status='2' 并写审计。返回处理条数（幂等）。
     */
    int expireOverdue();
}