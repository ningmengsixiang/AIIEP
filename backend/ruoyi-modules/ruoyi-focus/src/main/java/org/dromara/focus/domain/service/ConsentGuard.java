package org.dromara.focus.domain.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusConsentRecord;
import org.dromara.focus.mapper.FocusConsentRecordMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 知情同意护栏领域服务（DS01，R01 / R02 / AC-01 / AC-02 / AC-03）。
 *
 * <p>被评估发起、训练开始、观察记录、附件上传等采集入口统一调用：
 * 无有效同意抛 40301；有有效同意但未勾选对应范围位抛 40302。</p>
 *
 * <ul>
 *   <li>有效同意 = 该儿童 {@code status='1'} 且 {@code expire_date >= 今天}（过期日期早于今日即失效，不依赖定时任务先行置状态）；</li>
 *   <li>范围位（1–512，见 {@code ConsentScopes}）：1 评估与训练数据 / 2 影像与眼动数据 / 4 向转介机构共享 /
 *   8 筛查视频 / 16 辅助检查 / 32 数疗与AI对话 / 64 家庭任务与打卡 / 128 课堂观察与融合教育 /
 *   256 跨机构共享升级 / 512 远程督导，逐位校验；单项撤回后对应位从掩码移除，其余位不受影响。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Component
@RequiredArgsConstructor
public class ConsentGuard {

    private final FocusConsentRecordMapper consentMapper;

    /** 当前有效同意（status='1' 且 expire_date >= 今天），无则返回 null */
    public FocusConsentRecord currentValid(Long childId) {
        if (childId == null) {
            return null;
        }
        List<FocusConsentRecord> list = consentMapper.selectList(Wrappers.<FocusConsentRecord>lambdaQuery()
            .eq(FocusConsentRecord::getChildId, childId)
            .eq(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_VALID)
            .ge(FocusConsentRecord::getExpireDate, LocalDate.now())
            .orderByDesc(FocusConsentRecord::getExpireDate)
            .orderByDesc(FocusConsentRecord::getId)
            .last("limit 1"));
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    /**
     * 校验该儿童存在覆盖 scopeBit 的有效同意。
     *
     * @param childId  儿童ID
     * @param scopeBit 需要校验的范围位（1–512；传 0 仅校验存在有效同意）
     * @return 命中的有效同意记录
     */
    public FocusConsentRecord check(Long childId, int scopeBit) {
        FocusConsentRecord valid = currentValid(childId);
        if (valid == null) {
            throw FocusErrorCode.CONSENT_REQUIRED.exception();
        }
        if (scopeBit > 0) {
            int scope = valid.getScope() == null ? 0 : valid.getScope();
            if ((scope & scopeBit) != scopeBit) {
                throw FocusErrorCode.CONSENT_SCOPE_MISSING.exception();
            }
        }
        return valid;
    }

    /** 是否可采集（评估与训练数据，bit 1），不抛异常 */
    public boolean canCollect(Long childId) {
        return hasScope(childId, FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
    }

    /** 是否已单独同意影像与眼动采集（bit 2），不抛异常 */
    public boolean canCollectEye(Long childId) {
        return hasScope(childId, FocusConstants.CONSENT_SCOPE_EYE);
    }

    /** 当前有效同意是否覆盖 scopeBit（不抛异常） */
    public boolean hasScope(Long childId, int scopeBit) {
        FocusConsentRecord valid = currentValid(childId);
        if (valid == null) {
            return false;
        }
        if (scopeBit <= 0) {
            return true;
        }
        int scope = valid.getScope() == null ? 0 : valid.getScope();
        return (scope & scopeBit) == scopeBit;
    }
}