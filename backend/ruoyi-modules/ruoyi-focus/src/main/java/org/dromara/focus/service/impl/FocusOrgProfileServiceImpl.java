package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusOrgProfile;
import org.dromara.focus.domain.bo.FocusOrgProfileBo;
import org.dromara.focus.domain.vo.FocusOrgProfileVo;
import org.dromara.focus.mapper.FocusOrgProfileMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusOrgProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 机构资料服务实现（F1.1）
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusOrgProfileServiceImpl implements IFocusOrgProfileService {

    private static final List<String> ORG_TYPES = List.of("1", "2", "3", "4", "5");
    private static final List<String> LEVEL_CODES = List.of("0", "1", "2", "3");

    private final FocusOrgProfileMapper orgProfileMapper;
    private final AuditRecorder auditRecorder;

    @Override
    public FocusOrgProfileVo queryProfile() {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId) || FocusConstants.MASTER_TENANT.equals(tenantId)) {
            return null;
        }
        FocusOrgProfile profile = selectProfile(tenantId);
        return profile == null ? null : BeanUtil.copyProperties(profile, FocusOrgProfileVo.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(FocusOrgProfileBo bo) {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("无法获取当前租户");
        }
        if (!ORG_TYPES.contains(bo.getOrgType())) {
            throw new ServiceException("机构类型不合法");
        }
        if (StrUtil.isNotBlank(bo.getLevelCode()) && !LEVEL_CODES.contains(bo.getLevelCode())) {
            throw new ServiceException("定点等级不合法");
        }
        if (bo.getAgreementStart() != null && bo.getAgreementEnd() != null
            && bo.getAgreementEnd().isBefore(bo.getAgreementStart())) {
            throw new ServiceException("协议结束日期不能早于开始日期");
        }
        FocusOrgProfile existing = selectProfile(tenantId);
        String before = existing == null ? null : JSONUtil.toJsonStr(BeanUtil.copyProperties(existing, FocusOrgProfileVo.class));
        if (existing == null) {
            FocusOrgProfile profile = BeanUtil.copyProperties(bo, FocusOrgProfile.class);
            profile.setId(null);
            profile.setTenantId(tenantId);
            profile.setInitStatus("0");
            profile.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
            orgProfileMapper.insert(profile);
        } else {
            LambdaUpdateWrapper<FocusOrgProfile> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusOrgProfile::getId, existing.getId())
                .eq(FocusOrgProfile::getTenantId, tenantId)
                .set(FocusOrgProfile::getOrgName, bo.getOrgName())
                .set(FocusOrgProfile::getOrgType, bo.getOrgType())
                .set(FocusOrgProfile::getLevelCode, bo.getLevelCode())
                .set(FocusOrgProfile::getLicenseNo, bo.getLicenseNo())
                .set(FocusOrgProfile::getAgreementNo, bo.getAgreementNo())
                .set(FocusOrgProfile::getAgreementStart, bo.getAgreementStart())
                .set(FocusOrgProfile::getAgreementEnd, bo.getAgreementEnd())
                .set(FocusOrgProfile::getLegalPerson, bo.getLegalPerson())
                .set(FocusOrgProfile::getContactName, bo.getContactName())
                .set(FocusOrgProfile::getContactPhone, bo.getContactPhone())
                .set(FocusOrgProfile::getAddress, bo.getAddress())
                .set(FocusOrgProfile::getIntro, bo.getIntro());
            orgProfileMapper.update(new FocusOrgProfile(), uw);
        }
        FocusOrgProfile after = selectProfile(tenantId);
        auditRecorder.record(tenantId, "org", "edit", "org_profile", String.valueOf(after == null ? null : after.getId()),
            bo.getOrgName(), before, JSONUtil.toJsonStr(BeanUtil.copyProperties(after, FocusOrgProfileVo.class)), "1", null);
    }

    private FocusOrgProfile selectProfile(String tenantId) {
        return TenantHelper.ignore(() -> orgProfileMapper.selectOne(
            new LambdaQueryWrapper<FocusOrgProfile>().eq(FocusOrgProfile::getTenantId, tenantId)));
    }
}
