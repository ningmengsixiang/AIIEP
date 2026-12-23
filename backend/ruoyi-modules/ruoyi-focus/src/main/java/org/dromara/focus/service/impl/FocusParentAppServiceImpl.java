package org.dromara.focus.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDataAccessLog;
import org.dromara.focus.domain.FocusDataShareGrant;
import org.dromara.focus.domain.FocusConsentRecord;
import org.dromara.focus.domain.FocusEvalReference;
import org.dromara.focus.domain.FocusFamilyObservation;
import org.dromara.focus.domain.FocusHomeTask;
import org.dromara.focus.domain.FocusHomeTaskComment;
import org.dromara.focus.domain.FocusReport;
import org.dromara.focus.domain.FocusSupervisionAppointment;
import org.dromara.focus.domain.FocusFamilyBinding;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.domain.bo.FocusFamilyBindCodeBo;
import org.dromara.focus.domain.bo.FocusParentActionBo;
import org.dromara.focus.domain.bo.FocusParentBindBo;
import org.dromara.focus.domain.bo.FocusParentLoginBo;
import org.dromara.focus.domain.bo.FocusParentNotifyPrefBo;
import org.dromara.focus.domain.bo.FocusParentProfileBo;
import org.dromara.focus.domain.bo.FocusParentSendCodeBo;
import org.dromara.focus.domain.event.FamilyBindingEvent;
import org.dromara.focus.domain.event.ShareGrantRevokedEvent;
import org.dromara.focus.domain.vo.FocusParentChildVo;
import org.dromara.focus.domain.vo.FocusParentGrantVo;
import org.dromara.focus.domain.vo.FocusParentLoginVo;
import org.dromara.focus.domain.vo.FocusParentMessageVo;
import org.dromara.focus.domain.vo.FocusParentProfileVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDataAccessLogMapper;
import org.dromara.focus.mapper.FocusDataShareGrantMapper;
import org.dromara.focus.mapper.FocusConsentRecordMapper;
import org.dromara.focus.mapper.FocusEvalReferenceMapper;
import org.dromara.focus.mapper.FocusFamilyObservationMapper;
import org.dromara.focus.mapper.FocusHomeTaskCommentMapper;
import org.dromara.focus.mapper.FocusHomeTaskMapper;
import org.dromara.focus.mapper.FocusReportMapper;
import org.dromara.focus.mapper.FocusSupervisionAppointmentMapper;
import org.dromara.focus.mapper.FocusFamilyBindingMapper;
import org.dromara.focus.mapper.FocusFamilyGuardianMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusParentAppService;
import org.dromara.focus.service.ParentTokenService;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 家长端 H5 应用服务实现（T31）。
 *
 * <p>家长账号跨租户（focus_family_guardian 固定 tenant=000000），绑定关系表记录儿童所属租户；
 * 所有儿童相关读取均先校验本人有效绑定，不暴露其他儿童信息。平台级表统一在
 * {@link TenantHelper#ignore} 中显式带归属条件。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusParentAppServiceImpl implements IFocusParentAppService {

    public static final String PRIVACY_POLICY_VERSION = "v2.0-2026-12";
    private static final String MASTER_TENANT = "000000";
    private static final String SMS_CODE_PREFIX = "focus:parent:sms:code:";
    private static final String SMS_LIMIT_PREFIX = "focus:parent:sms:limit:";
    private static final String BIND_CODE_PREFIX = "focus:parent:bind:";
    private static final String MSG_READ_PREFIX = "focus:parent:msgread:";
    private static final String PATH_SEP = "|";
    private static final long DAY_MS = 24L * 3600 * 1000;
    private static final long MAX_GRANT_SPAN_MS = 30L * DAY_MS;
    private static final String DEFAULT_PERMISSIONS =
        "[\"checkin\",\"observation\",\"message\",\"appointment\",\"sign\",\"grant\",\"privacy\"]";
    private static final Map<String, String> PERMISSION_LABELS = Map.of(
        "checkin", "打卡", "observation", "观察回填", "message", "留言", "appointment", "预约",
        "sign", "签字", "grant", "授权", "privacy", "隐私");
    private static final Map<Integer, String> SCOPE_LABELS = new LinkedHashMap<>();
    private static final Map<Integer, String> CONSENT_SCOPE_LABELS = new LinkedHashMap<>();

    static {
        SCOPE_LABELS.put(1, "报告摘要");
        SCOPE_LABELS.put(2, "报告全文");
        SCOPE_LABELS.put(3, "评估数据");
        SCOPE_LABELS.put(4, "计划数据");
        CONSENT_SCOPE_LABELS.put(1, "评估与训练数据");
        CONSENT_SCOPE_LABELS.put(2, "影像与眼动数据");
        CONSENT_SCOPE_LABELS.put(4, "向转介机构共享");
        CONSENT_SCOPE_LABELS.put(8, "筛查视频");
        CONSENT_SCOPE_LABELS.put(16, "辅助检查");
        CONSENT_SCOPE_LABELS.put(32, "数字疗法与 AI 对话");
        CONSENT_SCOPE_LABELS.put(64, "家庭任务与打卡");
        CONSENT_SCOPE_LABELS.put(128, "课堂观察与融合教育");
        CONSENT_SCOPE_LABELS.put(256, "跨机构共享升级");
        CONSENT_SCOPE_LABELS.put(512, "远程督导");
    }

    private final FocusFamilyGuardianMapper guardianMapper;
    private final FocusFamilyBindingMapper bindingMapper;
    private final FocusChildMapper childMapper;
    private final FocusDataShareGrantMapper grantMapper;
    private final FocusDataAccessLogMapper accessLogMapper;
    private final FocusEvalReferenceMapper evalRefMapper;
    private final FocusHomeTaskMapper homeTaskMapper;
    private final FocusHomeTaskCommentMapper homeTaskCommentMapper;
    private final FocusSupervisionAppointmentMapper supervisionMapper;
    private final FocusFamilyObservationMapper familyObsMapper;
    private final FocusReportMapper reportMapper;
    private final FocusConsentRecordMapper consentRecordMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;
    private final ParentTokenService parentTokenService;
    private final GlobalIndexMatchService matchService;
    private final ChildScopeService childScopeService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${focus.parent.bind.expire-days:7}")
    private int defaultBindExpireDays;
    @Value("${captcha.enable:false}")
    private boolean captchaEnabled;

    // ==================== 认证 ====================

    @Override
    public Map<String, Object> sendCode(FocusParentSendCodeBo bo) {
        String phone = StrUtil.trim(bo.getPhone());
        if (captchaEnabled) {
            String uuid = StrUtil.trim(bo.getCaptchaUuid());
            String input = StrUtil.trim(bo.getCaptchaCode());
            if (StrUtil.isBlank(uuid) || StrUtil.isBlank(input)) {
                throw new ServiceException("请输入图形验证码", 400);
            }
            String key = GlobalConstants.CAPTCHA_CODE_KEY + uuid;
            String expected = RedisUtils.getCacheObject(key);
            RedisUtils.deleteObject(key);
            if (StrUtil.isBlank(expected) || !expected.equalsIgnoreCase(input)) {
                throw new ServiceException("图形验证码错误或已过期", 400);
            }
        }
        boolean first = RedisUtils.setObjectIfAbsent(SMS_LIMIT_PREFIX + phone, "1", Duration.ofSeconds(60));
        if (!first) {
            throw new ServiceException("发送太频繁，请 60 秒后再试", 429);
        }
        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        RedisUtils.setCacheObject(SMS_CODE_PREFIX + phone, code, Duration.ofMinutes(5));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("expireSeconds", 300);
        out.put("resendAfter", 60);
        if (parentTokenService.exposeCode()) {
            out.put("devCode", code);
        }
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentLoginVo login(FocusParentLoginBo bo) {
        String phone = StrUtil.trim(bo.getPhone());
        String codeKey = SMS_CODE_PREFIX + phone;
        String code = RedisUtils.getCacheObject(codeKey);
        if (StrUtil.isBlank(code)) {
            throw new ServiceException("验证码已过期，请重新获取", 400);
        }
        if (!code.equals(StrUtil.trim(bo.getCode()))) {
            throw new ServiceException("验证码错误，请重新输入", 400);
        }
        RedisUtils.deleteObject(codeKey);

        String phoneHash = matchService.phoneHash(phone);
        FocusFamilyGuardian guardian = TenantHelper.ignore(() -> guardianMapper.selectOne(
            Wrappers.<FocusFamilyGuardian>lambdaQuery().eq(FocusFamilyGuardian::getPhoneHash, phoneHash).last("limit 1")));
        boolean firstLogin = false;
        boolean privacyJustAgreed = false;
        Date now = new Date();
        if (guardian == null) {
            firstLogin = true;
            guardian = new FocusFamilyGuardian();
            guardian.setId(IdWorker.getId());
            guardian.setTenantId(MASTER_TENANT);
            guardian.setPhoneEnc(phone);
            guardian.setPhoneHash(phoneHash);
            guardian.setStatus("1");
            guardian.setDataSource("6");
            guardian.setDelFlag("0");
            guardian.setCreateTime(now);
            guardian.setUpdateTime(now);
            if (Boolean.TRUE.equals(bo.getPrivacyAgreed())) {
                guardian.setPrivacyAgreedAt(now);
                privacyJustAgreed = true;
            }
            FocusFamilyGuardian toSave = guardian;
            TenantHelper.ignore(() -> guardianMapper.insert(toSave));
            auditParent(MASTER_TENANT, "register", "guardian", String.valueOf(guardian.getId()),
                maskPhone(phone), null, "首次登录创建家长账号");
        } else if (!"1".equals(guardian.getStatus())) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        if (Boolean.TRUE.equals(bo.getPrivacyAgreed()) && guardian.getPrivacyAgreedAt() == null) {
            guardian.setPrivacyAgreedAt(now);
            privacyJustAgreed = true;
        }
        guardian.setLastLoginAt(now);
        guardian.setUpdateTime(now);
        FocusFamilyGuardian toUpdate = guardian;
        TenantHelper.ignore(() -> guardianMapper.updateById(toUpdate));
        auditParent(MASTER_TENANT, "login", "guardian", String.valueOf(guardian.getId()),
            maskPhone(phone), null, firstLogin ? "首次登录" : "验证码登录");
        if (privacyJustAgreed) {
            auditParent(MASTER_TENANT, "agree_privacy", "guardian", String.valueOf(guardian.getId()),
                maskPhone(phone), null, "登录时同意隐私政策 " + PRIVACY_POLICY_VERSION);
        }

        List<FocusFamilyBinding> bindings = activeBindings(guardian.getId());
        String token = parentTokenService.issue(guardian.getId());
        FocusParentLoginVo vo = new FocusParentLoginVo();
        vo.setToken(token);
        vo.setTokenType("Bearer");
        vo.setExpireIn(parentTokenService.ttlSeconds());
        vo.setGuardianId(guardian.getId());
        vo.setPhoneMask(maskPhone(phone));
        vo.setName(guardian.getName());
        vo.setRelation(guardian.getRelation());
        vo.setRelationLabel(relationLabel(guardian.getRelation()));
        vo.setPrivacyAgreed(guardian.getPrivacyAgreedAt() != null);
        vo.setPrivacyPolicyVersion(PRIVACY_POLICY_VERSION);
        vo.setChildrenCount(bindings.size());
        vo.setFirstLogin(firstLogin);
        return vo;
    }

    @Override
    public void logout(String authorization) {
        parentTokenService.revoke(authorization);
    }

    // ==================== 我的 ====================

    @Override
    public FocusParentProfileVo me(Long guardianId) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        return toProfile(g);
    }

    @Override
    public FocusParentProfileVo updateProfile(Long guardianId, FocusParentProfileBo bo) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        boolean changed = false;
        if (bo != null && bo.getName() != null) {
            String name = StrUtil.trim(bo.getName());
            if (StrUtil.isBlank(name)) {
                throw new ServiceException("姓名不能为空", 400);
            }
            g.setName(name);
            changed = true;
        }
        if (bo != null && bo.getRelation() != null) {
            String relation = StrUtil.trim(bo.getRelation());
            if (StrUtil.isBlank(relation)) {
                throw new ServiceException("与儿童关系不能为空", 400);
            }
            if (!List.of("1", "2", "3", "4").contains(relation)) {
                throw new ServiceException("与儿童关系不合法（1父 2母 3祖辈 4其他）", 400);
            }
            g.setRelation(relation);
            changed = true;
        }
        if (!changed) {
            throw new ServiceException("没有可更新的内容", 400);
        }
        g.setUpdateTime(new Date());
        TenantHelper.ignore(() -> guardianMapper.updateById(g));
        auditParent(MASTER_TENANT, "update_profile", "guardian", String.valueOf(guardianId),
            g.getName(), null, "修改姓名 / 关系");
        return toProfile(g);
    }

    @Override
    public FocusParentProfileVo agreePrivacy(Long guardianId) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        if (g.getPrivacyAgreedAt() == null) {
            g.setPrivacyAgreedAt(new Date());
            g.setUpdateTime(new Date());
            TenantHelper.ignore(() -> guardianMapper.updateById(g));
            auditParent(MASTER_TENANT, "agree_privacy", "guardian", String.valueOf(guardianId),
                "隐私政策 " + PRIVACY_POLICY_VERSION, null, "同意隐私政策与个人信息收集清单");
        }
        return toProfile(g);
    }

    @Override
    public FocusParentProfileVo updateNotifyPref(Long guardianId, FocusParentNotifyPrefBo bo) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        Map<String, Object> pref = parseNotifyPref(g.getNotifyPrefJson());
        if (bo != null) {
            if (bo.getEnabled() != null) {
                pref.put("enabled", bo.getEnabled());
            }
            if (bo.getInappEnabled() != null) {
                pref.put("inappEnabled", bo.getInappEnabled());
            }
            if (bo.getTemplateEnabled() != null) {
                pref.put("templateEnabled", bo.getTemplateEnabled());
            }
            if (bo.getFrequency() != null) {
                String f = StrUtil.trim(bo.getFrequency());
                if (!List.of("immediate", "daily", "weekly").contains(f)) {
                    throw new ServiceException("提醒频率不合法（immediate / daily / weekly）", 400);
                }
                pref.put("frequency", f);
            }
            if (bo.getQuietStart() != null) {
                pref.put("quietStart", validateTime(bo.getQuietStart(), "静默开始时间"));
            }
            if (bo.getQuietEnd() != null) {
                pref.put("quietEnd", validateTime(bo.getQuietEnd(), "静默结束时间"));
            }
        }
        g.setNotifyPrefJson(JSONUtil.toJsonStr(pref));
        g.setUpdateTime(new Date());
        TenantHelper.ignore(() -> guardianMapper.updateById(g));
        auditParent(MASTER_TENANT, "update_notify_pref", "guardian", String.valueOf(guardianId),
            g.getName(), null, "更新提醒偏好");
        return toProfile(g);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeAccount(Long guardianId, String authorization, FocusParentActionBo bo) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        if (bo == null || !Boolean.TRUE.equals(bo.getConfirm())) {
            throw new ServiceException("请二次确认注销账号", 400);
        }
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        boolean primaryAny = bindings.stream().anyMatch(b -> "1".equals(b.getIsPrimary()));
        if (!primaryAny) {
            throw FocusErrorCode.PARENT_NOT_PRIMARY.exception();
        }
        Date now = new Date();
        String reason = StrUtil.blankToDefault(StrUtil.trim(bo.getReason()), "家长申请注销账号");
        for (FocusFamilyBinding b : bindings) {
            b.setStatus("2");
            b.setUnbindAt(now);
            b.setUnbindReason("账号注销");
            b.setUpdateTime(now);
            bindingMapper.updateById(b);
            if ("1".equals(b.getIsPrimary())) {
                promoteAnotherGuardian(b.getChildId(), b.getTenantId(), guardianId);
            }
            eventPublisher.publishEvent(new FamilyBindingEvent(b.getTenantId(), guardianId, b.getId(),
                b.getChildId(), "close_account", reason, now));
        }
        Map<String, Object> pref = parseNotifyPref(g.getNotifyPrefJson());
        pref.put("enabled", false);
        g.setNotifyPrefJson(JSONUtil.toJsonStr(pref));
        g.setStatus("2");
        g.setUpdateTime(now);
        TenantHelper.ignore(() -> guardianMapper.updateById(g));
        parentTokenService.revoke(authorization);
        auditParent(MASTER_TENANT, "close_account", "guardian", String.valueOf(guardianId),
            maskPhone(g.getPhoneEnc()), null, "解绑 " + bindings.size() + " 条绑定；" + reason);
    }

    // ==================== 儿童与绑定 ====================

    @Override
    public List<FocusParentChildVo> children(Long guardianId) {
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        List<FocusParentChildVo> list = new ArrayList<>();
        Map<String, String> tenantNames = new HashMap<>();
        for (FocusFamilyBinding b : bindings) {
            FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(b.getChildId()));
            if (child == null || "1".equals(child.getDelFlag())) {
                continue;
            }
            list.add(toChildVo(b, child, tenantName(tenantNames, child.getTenantId())));
        }
        list.sort(Comparator.comparing((FocusParentChildVo v) -> Boolean.TRUE.equals(v.getIsPrimary()) ? 0 : 1)
            .thenComparing(v -> v.getBindAt() == null ? 0L : -v.getBindAt().getTime())
            .thenComparing(v -> v.getBindingId() == null ? 0L : -v.getBindingId()));
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentChildVo bind(Long guardianId, FocusParentBindBo bo) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        String code = StrUtil.trim(bo.getCode()).toUpperCase();
        String key = BIND_CODE_PREFIX + code;
        String raw = RedisUtils.getCacheObject(key);
        if (StrUtil.isBlank(raw)) {
            throw new ServiceException("绑定码无效、已使用或已过期，请向治疗师重新获取", 400);
        }
        JSONObject obj;
        try {
            obj = JSONUtil.parseObj(raw);
        } catch (Exception e) {
            RedisUtils.deleteObject(key);
            throw new ServiceException("绑定码无效，请向治疗师重新获取", 400);
        }
        long expireAt = obj.getLong("expireAt", 0L);
        if (expireAt <= System.currentTimeMillis()) {
            RedisUtils.deleteObject(key);
            throw new ServiceException("绑定码已过期，请向治疗师重新获取", 400);
        }
        Long childId = obj.getLong("childId");
        String tenantId = obj.getStr("tenantId");
        String storedSource = StrUtil.blankToDefault(obj.getStr("bindSource"), "1");
        FocusChild child = childId == null ? null : TenantHelper.ignore(() -> childMapper.selectById(childId));
        if (child == null || "1".equals(child.getDelFlag()) || "0".equals(child.getStatus())
            || !Objects.equals(tenantId, child.getTenantId())) {
            throw new ServiceException("绑定码对应儿童档案不存在或已作废", 400);
        }
        List<FocusFamilyBinding> existing = activeBindings(guardianId);
        boolean already = existing.stream().anyMatch(b -> Objects.equals(b.getChildId(), childId));
        if (already) {
            throw new ServiceException("已绑定该儿童，无需重复绑定", 400);
        }
        // 一次性：校验通过后立即消费
        RedisUtils.deleteObject(key);

        String source = storedSource;
        if (bo.getSource() != null) {
            if (!List.of("1", "2", "3").contains(bo.getSource())) {
                throw new ServiceException("绑定方式不合法", 400);
            }
            source = bo.getSource();
        }
        Long primaryCount = TenantHelper.ignore(() -> bindingMapper.selectCount(
            Wrappers.<FocusFamilyBinding>lambdaQuery()
                .eq(FocusFamilyBinding::getTenantId, child.getTenantId())
                .eq(FocusFamilyBinding::getChildId, childId)
                .eq(FocusFamilyBinding::getStatus, "1")
                .eq(FocusFamilyBinding::getIsPrimary, "1")));
        boolean primary = primaryCount == null || primaryCount == 0;
        Date now = new Date();
        FocusFamilyBinding b = new FocusFamilyBinding();
        b.setId(IdWorker.getId());
        b.setTenantId(child.getTenantId());
        b.setGuardianId(guardianId);
        b.setChildId(childId);
        b.setBindSource(source);
        b.setIsPrimary(primary ? "1" : "0");
        b.setStatus("1");
        b.setBindAt(now);
        b.setPermissionsJson(DEFAULT_PERMISSIONS);
        b.setDelFlag("0");
        b.setCreateTime(now);
        b.setUpdateTime(now);
        bindingMapper.insert(b);
        if (primary) {
            child.setPrimaryGuardianId(guardianId);
            child.setUpdateTime(now);
            TenantHelper.ignore(() -> childMapper.updateById(child));
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("guardianId", guardianId);
        after.put("bindingId", b.getId());
        after.put("childId", childId);
        after.put("bindSource", source);
        after.put("isPrimary", primary);
        auditParent(child.getTenantId(), "bind", "family_binding", String.valueOf(b.getId()),
            child.getChildNo(), null, JSONUtil.toJsonStr(after), reasonText("绑定儿童 " + maskName(child.getName())));
        eventPublisher.publishEvent(new FamilyBindingEvent(child.getTenantId(), guardianId, b.getId(),
            childId, "bind", "家长自助绑定", now));
        return toChildVo(b, child, tenantName(new HashMap<>(), child.getTenantId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long guardianId, Long bindingId, FocusParentActionBo bo) {
        requireGuardian(guardianId);
        if (bo == null || !Boolean.TRUE.equals(bo.getConfirm())) {
            throw new ServiceException("请二次确认解绑", 400);
        }
        FocusFamilyBinding b = requireOwnBinding(guardianId, bindingId);
        FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(b.getChildId()));
        Date now = new Date();
        String reason = StrUtil.blankToDefault(StrUtil.trim(bo.getReason()), "家长主动解绑");
        b.setStatus("2");
        b.setUnbindAt(now);
        b.setUnbindReason(reason);
        b.setUpdateTime(now);
        bindingMapper.updateById(b);
        if ("1".equals(b.getIsPrimary())) {
            promoteAnotherGuardian(b.getChildId(), b.getTenantId(), guardianId);
        }
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("guardianId", guardianId);
        before.put("bindingId", b.getId());
        before.put("status", "1");
        Map<String, Object> after = new LinkedHashMap<>(before);
        after.put("status", "2");
        after.put("isPrimary", b.getIsPrimary());
        auditParent(b.getTenantId(), "unbind", "family_binding", String.valueOf(b.getId()),
            child == null ? String.valueOf(b.getChildId()) : child.getChildNo(),
            JSONUtil.toJsonStr(before), JSONUtil.toJsonStr(after), reason);
        eventPublisher.publishEvent(new FamilyBindingEvent(b.getTenantId(), guardianId, b.getId(),
            b.getChildId(), "unbind", reason, now));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentChildVo setPrimary(Long guardianId, Long bindingId) {
        requireGuardian(guardianId);
        FocusFamilyBinding b = requireOwnBinding(guardianId, bindingId);
        if ("1".equals(b.getIsPrimary())) {
            FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(b.getChildId()));
            return toChildVo(b, child, tenantName(new HashMap<>(), b.getTenantId()));
        }
        Date now = new Date();
        TenantHelper.ignore(() -> bindingMapper.update(null, Wrappers.<FocusFamilyBinding>lambdaUpdate()
            .eq(FocusFamilyBinding::getTenantId, b.getTenantId())
            .eq(FocusFamilyBinding::getChildId, b.getChildId())
            .eq(FocusFamilyBinding::getStatus, "1")
            .set(FocusFamilyBinding::getIsPrimary, "0")
            .set(FocusFamilyBinding::getUpdateTime, now)));
        b.setIsPrimary("1");
        b.setUpdateTime(now);
        bindingMapper.updateById(b);
        FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(b.getChildId()));
        if (child != null) {
            child.setPrimaryGuardianId(guardianId);
            child.setUpdateTime(now);
            TenantHelper.ignore(() -> childMapper.updateById(child));
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("guardianId", guardianId);
        after.put("bindingId", b.getId());
        after.put("isPrimary", true);
        auditParent(b.getTenantId(), "set_primary", "family_binding", String.valueOf(b.getId()),
            child == null ? String.valueOf(b.getChildId()) : child.getChildNo(),
            null, JSONUtil.toJsonStr(after), "设为主监护人，原主监护人降级");
        eventPublisher.publishEvent(new FamilyBindingEvent(b.getTenantId(), guardianId, b.getId(),
            b.getChildId(), "set_primary", "设为主监护人", now));
        return toChildVo(b, child, tenantName(new HashMap<>(), b.getTenantId()));
    }

    @Override
    public List<Map<String, Object>> consents(Long guardianId, Long childId) {
        FocusFamilyBinding b = requireOwnBindingByChild(guardianId, childId);
        return jdbcTemplate.queryForList(
            "select id, consent_no as consentNo, consent_type as consentType, scope, scope_withdraw_json as scopeWithdrawJson, "
                + "version_no as versionNo, signer_name as signerName, signer_relation as signerRelation, "
                + "date_format(sign_time, '%Y-%m-%d %H:%i:%s') as signTime, "
                + "date_format(expire_date, '%Y-%m-%d') as expireDate, status, withdraw_reason as withdrawReason, "
                + "date_format(withdraw_time, '%Y-%m-%d %H:%i:%s') as withdrawTime "
                + "from focus_consent_record where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by sign_time desc, id desc",
            b.getTenantId(), childId).stream().map(row -> {
                Map<String, Object> m = new LinkedHashMap<>(row);
                Integer scope = row.get("scope") == null ? 0 : ((Number) row.get("scope")).intValue();
                m.put("scopeLabels", scopeLabels(scope));
                m.put("statusLabel", consentStatusLabel(StrUtil.toStringOrNull(row.get("status"))));
                return m;
            }).toList();
    }

    // ==================== 授权中心 ====================

    @Override
    public List<FocusParentGrantVo> grants(Long guardianId) {
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        if (bindings.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, FocusFamilyBinding> byChild = new HashMap<>();
        for (FocusFamilyBinding b : bindings) {
            byChild.putIfAbsent(b.getChildId(), b);
        }
        List<FocusDataShareGrant> grants = TenantHelper.ignore(() -> grantMapper.selectList(
            Wrappers.<FocusDataShareGrant>lambdaQuery()
                .in(FocusDataShareGrant::getChildId, byChild.keySet())
                .orderByDesc(FocusDataShareGrant::getExpireAt)
                .orderByDesc(FocusDataShareGrant::getId)));
        List<FocusParentGrantVo> list = new ArrayList<>();
        for (FocusDataShareGrant g : grants) {
            FocusFamilyBinding b = byChild.get(g.getChildId());
            if (b == null) {
                continue;
            }
            list.add(toGrantVo(g, b));
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentGrantVo revokeGrant(Long guardianId, Long grantId, FocusParentActionBo bo) {
        FocusDataShareGrant g = requireGrant(grantId);
        FocusFamilyBinding b = requireOwnBindingByChild(guardianId, g.getChildId());
        if (!"1".equals(b.getIsPrimary())) {
            throw FocusErrorCode.PARENT_NOT_PRIMARY.exception();
        }
        if (bo == null || !Boolean.TRUE.equals(bo.getConfirm())) {
            throw new ServiceException("请二次确认撤回授权", 400);
        }
        if ("2".equals(g.getStatus())) {
            throw new ServiceException("授权已撤销，无需重复操作", 400);
        }
        if ("3".equals(g.getStatus()) || (g.getExpireAt() != null && g.getExpireAt().before(new Date()))) {
            throw new ServiceException("授权已过期，不可撤回", 400);
        }
        String reason = StrUtil.blankToDefault(StrUtil.trim(bo.getReason()), "家长撤回授权");
        g.setStatus("2");
        g.setRevokedBy(guardianId);
        g.setRevokeReason(reason);
        g.setUpdateTime(new Date());
        TenantHelper.ignore(() -> grantMapper.updateById(g));
        int invalidated = TenantHelper.ignore(() -> evalRefMapper.update(null,
            Wrappers.<FocusEvalReference>lambdaUpdate()
                .eq(FocusEvalReference::getGrantId, grantId)
                .eq(FocusEvalReference::getStatus, "1")
                .set(FocusEvalReference::getStatus, "2")
                .set(FocusEvalReference::getUpdateTime, new Date())));
        auditParent(g.getFromTenantId(), "revoke_grant", "share_grant", String.valueOf(grantId),
            g.getGrantNo(), JSONUtil.toJsonStr(snapshotGrant(g)), JSONUtil.toJsonStr(snapshotGrant(g)),
            "家长 " + guardianId + " 撤回：" + reason + "；失效评估引用 " + invalidated + " 条");
        eventPublisher.publishEvent(new ShareGrantRevokedEvent(g.getId(), g.getGrantNo(), g.getFromTenantId(),
            g.getToTenantId(), g.getChildId(), reason));
        return toGrantVo(g, b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentGrantVo renewGrant(Long guardianId, Long grantId, FocusParentActionBo bo) {
        FocusDataShareGrant g = requireGrant(grantId);
        FocusFamilyBinding b = requireOwnBindingByChild(guardianId, g.getChildId());
        if (!"1".equals(b.getIsPrimary())) {
            throw FocusErrorCode.PARENT_NOT_PRIMARY.exception();
        }
        if (bo == null || !Boolean.TRUE.equals(bo.getConfirm())) {
            throw new ServiceException("请再确认续期", 400);
        }
        if (!"1".equals(g.getStatus())) {
            throw new ServiceException("仅有效授权可续期", 400);
        }
        if (g.getExpireAt() != null && g.getExpireAt().before(new Date())) {
            throw new ServiceException("授权已过期，不可续期", 400);
        }
        int addDays = bo.getAdditionalDays() == null ? 0 : bo.getAdditionalDays();
        if (addDays < 1 || addDays > 30) {
            throw new ServiceException("续期天数须为 1–30 天", 400);
        }
        Date base = g.getExpireAt() == null ? new Date() : g.getExpireAt();
        Date newExpire = new Date(base.getTime() + addDays * DAY_MS);
        if (g.getStartTime() != null && newExpire.getTime() - g.getStartTime().getTime() > MAX_GRANT_SPAN_MS) {
            throw new ServiceException("续期后总跨度不得超过 30 天", 400);
        }
        g.setExpireAt(newExpire);
        g.setRenewCount((g.getRenewCount() == null ? 0 : g.getRenewCount()) + 1);
        g.setLastRenewAt(new Date());
        g.setUpdateTime(new Date());
        TenantHelper.ignore(() -> grantMapper.updateById(g));
        auditParent(g.getFromTenantId(), "renew_grant", "share_grant", String.valueOf(grantId),
            g.getGrantNo(), null, JSONUtil.toJsonStr(snapshotGrant(g)),
            "家长 " + guardianId + " 再次确认续期 " + addDays + " 天");
        return toGrantVo(g, b);
    }

    // ==================== 消息 ====================

    @Override
    public List<FocusParentMessageVo> messages(Long guardianId, Boolean unreadOnly) {
        FocusFamilyGuardian guardian = requireGuardian(guardianId);
        Map<String, Object> notifyPref = parseNotifyPref(guardian.getNotifyPrefJson());
        boolean notifyOn = !Boolean.FALSE.equals(notifyPref.get("enabled")) && !Boolean.FALSE.equals(notifyPref.get("inappEnabled"));
        boolean quietNow = FocusParentReportServiceImpl.isQuietNow(notifyPref);
        List<FocusParentMessageVo> list = new ArrayList<>();
        Map<String, String> tenantNames = new HashMap<>();
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        Map<Long, FocusFamilyBinding> byChild = new HashMap<>();
        for (FocusFamilyBinding b : bindings) {
            byChild.putIfAbsent(b.getChildId(), b);
            FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(b.getChildId()));
            if (child == null) {
                continue;
            }
            FocusParentMessageVo m = new FocusParentMessageVo();
            m.setId("bind:" + b.getId());
            m.setType("bind");
            m.setTypeLabel("绑定");
            m.setTitle("已绑定儿童档案");
            m.setContent("您已绑定 " + maskName(child.getName()) + "（" + tenantName(tenantNames, b.getTenantId())
                + "），" + ("1".equals(b.getIsPrimary()) ? "您是主监护人，可管理授权与注销。" : "您为普通监护人，可查看与打卡。"));
            m.setTime(b.getBindAt());
            m.setLink("/bind");
            list.add(m);
        }
        if (!byChild.isEmpty()) {
            List<FocusDataShareGrant> grants = TenantHelper.ignore(() -> grantMapper.selectList(
                Wrappers.<FocusDataShareGrant>lambdaQuery()
                    .in(FocusDataShareGrant::getChildId, byChild.keySet())
                    .orderByDesc(FocusDataShareGrant::getUpdateTime)
                    .last("limit 50")));
            Date now = new Date();
            for (FocusDataShareGrant g : grants) {
                FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(g.getChildId()));
                String childMask = child == null ? "**" : maskName(child.getName());
                if ("1".equals(g.getStatus()) && g.getReceiverConfirmedAt() == null) {
                    FocusParentMessageVo m = message("grant:" + g.getId() + ":confirm", "grant", "授权",
                        "共享授权待接收机构确认", maskName(child.getName()) + " 的授权 " + g.getGrantNo()
                            + " 已发出，等待 " + tenantName(tenantNames, g.getToTenantId()) + " 确认。",
                        g.getUpdateTime() == null ? g.getStartTime() : g.getUpdateTime(), "/me/grants");
                    list.add(m);
                }
                if ("1".equals(g.getStatus()) && g.getExpireAt() != null
                    && g.getExpireAt().getTime() - now.getTime() <= 7L * DAY_MS
                    && g.getExpireAt().after(now)) {
                    FocusParentMessageVo m = message("grant:" + g.getId() + ":expire", "grant", "授权",
                        "共享授权即将到期", childMask + " 对 " + tenantName(tenantNames, g.getToTenantId())
                            + " 的共享授权将于 " + fmtDateTime(g.getExpireAt()) + " 到期，如需继续共享请续期。",
                        now, "/me/grants");
                    list.add(m);
                }
                if ("2".equals(g.getStatus())) {
                    FocusParentMessageVo m = message("grant:" + g.getId() + ":revoked", "grant", "授权",
                        "共享授权已撤回", childMask + " 对 " + tenantName(tenantNames, g.getToTenantId())
                            + " 的共享授权已撤回，接收方将立即无法继续查看。",
                        g.getUpdateTime() == null ? now : g.getUpdateTime(), "/me/grants");
                    list.add(m);
                }
                List<Map<String, Object>> accesses = recentAccesses(g.getId(), 10);
                for (Map<String, Object> a : accesses) {
                    FocusParentMessageVo m = message("access:" + a.get("id"), "access", "访问",
                        "授权数据访问记录", tenantName(tenantNames, g.getToTenantId()) + " 的 "
                            + StrUtil.blankToDefault(StrUtil.toStringOrNull(a.get("operatorMask")), "工作人员")
                            + " 查看了 " + childMask + " 的授权数据（" + a.get("scopeLabel") + "）。",
                        (Date) a.get("accessTime"), "/me/grants");
                    list.add(m);
                }
            }
        }
        if (notifyOn && !byChild.isEmpty()) {
            appendFamilyReminders(list, byChild, notifyPref, quietNow);
        }
        Set<String> readSet = readMessageIds(guardianId);
        for (FocusParentMessageVo m : list) {
            m.setRead(readSet.contains(m.getId()));
            if (m.getQuietSuppressed() == null) {
                m.setQuietSuppressed(false);
            }
        }
        if (list.isEmpty()) {
            FocusParentMessageVo welcome = message("system:welcome", "system", "系统",
                "欢迎使用云端同行家长端", "完成隐私确认后，使用治疗师提供的绑定码绑定儿童，即可查看授权与服务。",
                new Date(), "/bind");
            welcome.setRead(readSet.contains(welcome.getId()));
            list.add(welcome);
        }
        list.sort(Comparator.comparing((FocusParentMessageVo m) -> m.getTime() == null ? 0L : m.getTime().getTime()).reversed());
        List<FocusParentMessageVo> out = new ArrayList<>();
        for (FocusParentMessageVo m : list) {
            if (Boolean.TRUE.equals(unreadOnly) && Boolean.TRUE.equals(m.getRead())) {
                continue;
            }
            out.add(m);
        }
        return out;
    }


    private void appendFamilyReminders(List<FocusParentMessageVo> list, Map<Long, FocusFamilyBinding> byChild,
                                       Map<String, Object> pref, boolean quietNow) {
        Set<Long> childIds = byChild.keySet();
        String freq = String.valueOf(pref.getOrDefault("frequency", "daily"));
        Date now = new Date();
        try {
            List<FocusHomeTask> tasks = TenantHelper.ignore(() -> homeTaskMapper.selectList(
                Wrappers.<FocusHomeTask>lambdaQuery().in(FocusHomeTask::getChildId, childIds)
                    .in(FocusHomeTask::getStatus, "0", "1").eq(FocusHomeTask::getDelFlag, "0")
                    .orderByAsc(FocusHomeTask::getDueDate).orderByDesc(FocusHomeTask::getId).last("limit 20")));
            if ("weekly".equals(freq)) {
                Map<Long, Long> pendingByChild = tasks.stream().filter(t -> "0".equals(t.getStatus()))
                    .collect(Collectors.groupingBy(FocusHomeTask::getChildId, Collectors.counting()));
                for (Map.Entry<Long, Long> e : pendingByChild.entrySet()) {
                    FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(e.getKey()));
                    FocusParentMessageVo m = message("task:" + e.getKey() + ":weekly", "task", "任务",
                        "本周家庭任务汇总", maskName(child == null ? "" : child.getName()) + " 本周还有 " + e.getValue()
                            + " 项家庭任务待打卡，请合理安排家庭训练时间。", now, "/task");
                    m.setQuietSuppressed(quietNow);
                    list.add(m);
                }
            } else {
                for (FocusHomeTask t : tasks.stream().limit(5).toList()) {
                    FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(t.getChildId()));
                    FocusParentMessageVo m = message("task:" + t.getId() + ":todo", "task", "任务",
                        "家庭任务待打卡：" + StrUtil.blankToDefault(t.getTitle(), "家庭训练任务"),
                        maskName(child == null ? "" : child.getName()) + " 的任务「" + StrUtil.blankToDefault(t.getTitle(), "家庭训练任务")
                            + "」" + ("0".equals(t.getStatus()) ? "待打卡" : "待治疗师点评") + "，截止 "
                            + (t.getDueDate() == null ? "—" : t.getDueDate()) + "。",
                        t.getCreateTime() == null ? now : t.getCreateTime(), "/task/" + t.getId());
                    m.setQuietSuppressed(quietNow);
                    list.add(m);
                }
            }
            List<FocusHomeTaskComment> comments = TenantHelper.ignore(() -> homeTaskCommentMapper.selectList(
                Wrappers.<FocusHomeTaskComment>lambdaQuery().gt(FocusHomeTaskComment::getAuthorId, 0)
                    .eq(FocusHomeTaskComment::getDelFlag, "0").orderByDesc(FocusHomeTaskComment::getCreateTime).last("limit 10")));
            int added = 0;
            for (FocusHomeTaskComment c : comments) {
                FocusHomeTask t = TenantHelper.ignore(() -> homeTaskMapper.selectById(c.getTaskId()));
                if (t == null || !childIds.contains(t.getChildId())) continue;
                FocusParentMessageVo m = message("comment:" + c.getId(), "comment", "点评",
                    "治疗师点评了家庭任务", "《" + StrUtil.blankToDefault(t.getTitle(), "家庭任务") + "》收到点评："
                        + StrUtil.subPre(StrUtil.blankToDefault(c.getContent(), "请查看任务详情"), 80),
                    c.getCreateTime() == null ? now : c.getCreateTime(), "/task/" + t.getId());
                m.setQuietSuppressed(quietNow);
                list.add(m);
                if (++added >= 5) break;
            }
            List<FocusSupervisionAppointment> sups = TenantHelper.ignore(() -> supervisionMapper.selectList(
                Wrappers.<FocusSupervisionAppointment>lambdaQuery().eq(FocusSupervisionAppointment::getGuardianId, byChild.values().iterator().next().getGuardianId())
                    .in(FocusSupervisionAppointment::getStatus, "1", "2", "3").eq(FocusSupervisionAppointment::getDelFlag, "0")
                    .orderByDesc(FocusSupervisionAppointment::getUpdateTime).last("limit 5")));
            for (FocusSupervisionAppointment sp : sups) {
                String title = switch (StrUtil.blankToDefault(sp.getStatus(), "")) {
                    case "1" -> "督导预约已确认"; case "2" -> "督导已完成"; default -> "督导预约已取消";
                };
                String content = "1".equals(sp.getStatus())
                    ? "预约时间：" + fmtDateTime(sp.getConfirmTime()) + "，方式：" + (sp.getWay() == null ? "待定" : sp.getWay())
                    : ("2".equals(sp.getStatus()) ? "治疗师已完成本次督导记录，可在督导记录中查看。"
                        : "预约已取消" + (StrUtil.isBlank(sp.getCancelReason()) ? "。" : "：" + sp.getCancelReason()));
                FocusParentMessageVo m = message("supervision:" + sp.getId() + ":" + sp.getStatus(), "supervision", "督导",
                    title, content, sp.getUpdateTime() == null ? (sp.getCreateTime() == null ? now : sp.getCreateTime()) : sp.getUpdateTime(), "/supervision");
                m.setQuietSuppressed(quietNow);
                list.add(m);
            }
            List<FocusReport> reports = TenantHelper.ignore(() -> reportMapper.selectList(
                Wrappers.<FocusReport>lambdaQuery().in(FocusReport::getChildId, childIds).eq(FocusReport::getStatus, "2")
                    .eq(FocusReport::getDelFlag, "0").orderByDesc(FocusReport::getSignedAt).last("limit 5")));
            for (FocusReport r : reports) {
                FocusParentMessageVo m = message("report:" + r.getId() + ":published", "report", "报告",
                    "新的阶段报告已发布", "报告 " + r.getReportNo() + " 已签发，可查看家长版摘要并在线签字确认。",
                    r.getSignedAt() == null ? (r.getCreateTime() == null ? now : r.getCreateTime()) : r.getSignedAt(), "/report");
                m.setQuietSuppressed(quietNow);
                list.add(m);
            }
            List<FocusFamilyObservation> obs = TenantHelper.ignore(() -> familyObsMapper.selectList(
                Wrappers.<FocusFamilyObservation>lambdaQuery().in(FocusFamilyObservation::getChildId, childIds)
                    .in(FocusFamilyObservation::getStatus, "2", "3").eq(FocusFamilyObservation::getDelFlag, "0")
                    .orderByDesc(FocusFamilyObservation::getUpdateTime).last("limit 5")));
            for (FocusFamilyObservation o : obs) {
                boolean passed = "2".equals(o.getStatus());
                FocusParentMessageVo m = message("observation:" + o.getId() + ":review", "observation", "家庭观察",
                    passed ? "家庭观察已复核" : "家庭观察需补充",
                    StrUtil.blankToDefault(o.getReviewComment(), passed ? "治疗师已复核您的家庭观察记录。" : "请补充家庭观察内容后重新提交。"),
                    o.getUpdateTime() == null ? (o.getCreateTime() == null ? now : o.getCreateTime()) : o.getUpdateTime(), "/observation/new");
                m.setQuietSuppressed(quietNow);
                list.add(m);
            }
            List<FocusConsentRecord> consents = TenantHelper.ignore(() -> consentRecordMapper.selectList(
                Wrappers.<FocusConsentRecord>lambdaQuery().in(FocusConsentRecord::getChildId, childIds)
                    .eq(FocusConsentRecord::getStatus, "1").eq(FocusConsentRecord::getDelFlag, "0")
                    .isNotNull(FocusConsentRecord::getExpireDate)
                    .le(FocusConsentRecord::getExpireDate, LocalDate.now().plusDays(30))
                    .ge(FocusConsentRecord::getExpireDate, LocalDate.now()).last("limit 5")));
            for (FocusConsentRecord c : consents) {
                FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(c.getChildId()));
                FocusParentMessageVo m = message("consent:" + c.getId() + ":expire", "consent", "同意续签",
                    "知情同意即将到期", maskName(child == null ? "" : child.getName()) + " 的同意书 " + c.getConsentNo()
                        + " 将于 " + c.getExpireDate() + " 到期，请及时联系机构续签。", c.getSignTime() == null ? now : c.getSignTime(), "/me/privacy");
                m.setQuietSuppressed(quietNow);
                list.add(m);
            }
        } catch (Exception e) {
            log.warn("家长提醒消息派生失败 guardianId={}", byChild.isEmpty() ? null : byChild.values().iterator().next().getGuardianId(), e);
        }
    }

    @Override
    public Map<String, Object> readMessage(Long guardianId, String messageId) {
        requireGuardian(guardianId);
        if (StrUtil.isBlank(messageId)) {
            throw new ServiceException("消息ID不能为空", 400);
        }
        RedisUtils.addCacheSet(MSG_READ_PREFIX + guardianId, StrUtil.subPre(messageId.trim(), 120));
        long unread = messages(guardianId, true).size();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("messageId", messageId);
        out.put("read", true);
        out.put("unreadCount", unread);
        return out;
    }

    // ==================== 管理端绑定码 ====================

    @Override
    public Map<String, Object> createBindCode(FocusFamilyBindCodeBo bo) {
        FocusChild child = childMapper.selectById(bo.getChildId());
        if (child == null || "1".equals(child.getDelFlag()) || "0".equals(child.getStatus())) {
            throw new ServiceException("儿童档案不存在或已作废", 404);
        }
        childScopeService.assertAccess(child);
        String source = StrUtil.blankToDefault(bo.getBindSource(), "1");
        if (!List.of("1", "2", "3").contains(source)) {
            throw new ServiceException("绑定来源不合法（1邀请码 2二维码 3治疗师派发）", 400);
        }
        int expireDays = bo.getExpireDays() == null ? defaultBindExpireDays : bo.getExpireDays();
        if (expireDays < 1 || expireDays > 30) {
            throw new ServiceException("有效期天数须为 1–30 天", 400);
        }
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        String code = null;
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
            }
            String candidate = sb.toString();
            Date expireAt = new Date(System.currentTimeMillis() + expireDays * DAY_MS);
            JSONObject payload = new JSONObject();
            payload.set("tenantId", child.getTenantId());
            payload.set("childId", child.getId());
            payload.set("bindSource", source);
            payload.set("expireAt", expireAt.getTime());
            payload.set("issuedBy", LoginHelper.getUserId());
            // 家长端为跨租户匿名访问（无租户上下文），绑定码必须写入无租户前缀的全局键，
            // 否则管理端请求会带上当前租户前缀（如 919652:），家长端永远读取不到。
            boolean ok = TenantHelper.ignore(() -> RedisUtils.setObjectIfAbsent(BIND_CODE_PREFIX + candidate, payload.toString(),
                Duration.ofDays(expireDays)));
            if (ok) {
                code = candidate;
                break;
            }
        }
        if (code == null) {
            throw new ServiceException("绑定码生成失败，请重试", 500);
        }
        Date expireAt = new Date(System.currentTimeMillis() + expireDays * DAY_MS);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        out.put("childId", child.getId());
        out.put("childNo", child.getChildNo());
        out.put("childNameMask", maskName(child.getName()));
        out.put("bindSource", source);
        out.put("bindSourceLabel", bindSourceLabel(source));
        out.put("expireDays", expireDays);
        out.put("expireAt", expireAt);
        out.put("qrPayload", "/parent/#/bind?code=" + code + "&source=" + source);
        out.put("oneTime", true);
        auditRecorder.record(child.getTenantId(), "parent", "create_bind_code", "family_bind_code",
            code, child.getChildNo(), null, JSONUtil.toJsonStr(out), "1", null,
            "生成家长绑定码（一次性，有效期 " + expireDays + " 天）");
        return out;
    }

    // ==================== 内部：账号 / 绑定 / 转换 ====================

    private FocusFamilyGuardian requireGuardian(Long guardianId) {
        FocusFamilyGuardian g = guardianId == null ? null : TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (g == null || !"1".equals(g.getStatus())) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return g;
    }

    private List<FocusFamilyBinding> activeBindings(Long guardianId) {
        return TenantHelper.ignore(() -> bindingMapper.selectList(Wrappers.<FocusFamilyBinding>lambdaQuery()
            .eq(FocusFamilyBinding::getGuardianId, guardianId)
            .eq(FocusFamilyBinding::getStatus, "1")
            .orderByDesc(FocusFamilyBinding::getIsPrimary)
            .orderByDesc(FocusFamilyBinding::getBindAt)
            .orderByDesc(FocusFamilyBinding::getId)));
    }

    private FocusFamilyBinding requireOwnBinding(Long guardianId, Long bindingId) {
        FocusFamilyBinding b = bindingId == null ? null
            : TenantHelper.ignore(() -> bindingMapper.selectById(bindingId));
        if (b == null || !Objects.equals(b.getGuardianId(), guardianId) || !"1".equals(b.getStatus())) {
            throw new ServiceException("绑定关系不存在或已解除", 404);
        }
        return b;
    }

    private FocusFamilyBinding requireOwnBindingByChild(Long guardianId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        List<FocusFamilyBinding> list = activeBindings(guardianId);
        for (FocusFamilyBinding b : list) {
            if (Objects.equals(b.getChildId(), childId)) {
                return b;
            }
        }
        throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
    }

    private FocusDataShareGrant requireGrant(Long grantId) {
        FocusDataShareGrant g = grantId == null ? null : TenantHelper.ignore(() -> grantMapper.selectById(grantId));
        if (g == null) {
            throw new ServiceException("共享授权不存在", 404);
        }
        return g;
    }

    /** 原主监护人解绑 / 注销后，从其余有效绑定中顺位提升一名主监护人；无则清空儿童主监护人 */
    private void promoteAnotherGuardian(Long childId, String tenantId, Long excludeGuardianId) {
        List<FocusFamilyBinding> others = TenantHelper.ignore(() -> bindingMapper.selectList(
            Wrappers.<FocusFamilyBinding>lambdaQuery()
                .eq(FocusFamilyBinding::getTenantId, tenantId)
                .eq(FocusFamilyBinding::getChildId, childId)
                .eq(FocusFamilyBinding::getStatus, "1")
                .ne(FocusFamilyBinding::getGuardianId, excludeGuardianId)
                .orderByAsc(FocusFamilyBinding::getBindAt)
                .orderByAsc(FocusFamilyBinding::getId)));
        Date now = new Date();
        Long newPrimary = null;
        if (CollUtil.isNotEmpty(others)) {
            FocusFamilyBinding next = others.get(0);
            next.setIsPrimary("1");
            next.setUpdateTime(now);
            bindingMapper.updateById(next);
            newPrimary = next.getGuardianId();
        }
        FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(childId));
        if (child != null && Objects.equals(child.getPrimaryGuardianId(), excludeGuardianId)) {
            if (newPrimary == null) {
                // MyBatis-Plus updateById 默认忽略 null 字段，清空主监护人须显式 set(null)
                TenantHelper.ignore(() -> childMapper.update(null, Wrappers.<FocusChild>lambdaUpdate()
                    .eq(FocusChild::getId, childId)
                    .set(FocusChild::getPrimaryGuardianId, null)
                    .set(FocusChild::getUpdateTime, now)));
            } else {
                child.setPrimaryGuardianId(newPrimary);
                child.setUpdateTime(now);
                TenantHelper.ignore(() -> childMapper.updateById(child));
            }
        }
    }

    private FocusParentProfileVo toProfile(FocusFamilyGuardian g) {
        FocusParentProfileVo vo = new FocusParentProfileVo();
        vo.setGuardianId(g.getId());
        vo.setPhoneMask(maskPhone(g.getPhoneEnc()));
        vo.setName(g.getName());
        vo.setNameMask(StrUtil.isBlank(g.getName()) ? null : maskName(g.getName()));
        vo.setRelation(g.getRelation());
        vo.setRelationLabel(relationLabel(g.getRelation()));
        vo.setStatus(g.getStatus());
        vo.setStatusLabel("1".equals(g.getStatus()) ? "正常" : "已注销");
        vo.setPrivacyAgreed(g.getPrivacyAgreedAt() != null);
        vo.setPrivacyAgreedAt(g.getPrivacyAgreedAt());
        vo.setLastLoginAt(g.getLastLoginAt());
        List<FocusFamilyBinding> bindings = activeBindings(g.getId());
        vo.setChildrenCount(bindings.size());
        vo.setPrimaryGuardian(bindings.stream().anyMatch(b -> "1".equals(b.getIsPrimary())));
        vo.setPrivacyPolicyVersion(PRIVACY_POLICY_VERSION);
        vo.setNotifyPref(parseNotifyPref(g.getNotifyPrefJson()));
        return vo;
    }

    private Map<String, Object> parseNotifyPref(String json) {
        Map<String, Object> pref = new LinkedHashMap<>();
        pref.put("enabled", true);
        pref.put("frequency", "daily");
        pref.put("quietStart", "21:00");
        pref.put("quietEnd", "08:00");
        pref.put("inappEnabled", true);
        pref.put("templateEnabled", true);
        if (StrUtil.isNotBlank(json)) {
            try {
                JSONObject obj = JSONUtil.parseObj(json);
                for (String key : obj.keySet()) {
                    pref.put(key, obj.get(key));
                }
            } catch (Exception ignored) {
                // 非法历史 JSON 回退默认值
            }
        }
        return pref;
    }

    private FocusParentChildVo toChildVo(FocusFamilyBinding b, FocusChild child, String institutionName) {
        FocusParentChildVo vo = new FocusParentChildVo();
        vo.setBindingId(b.getId());
        vo.setChildId(b.getChildId());
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setNameMask(maskName(child.getName()));
            vo.setGender(child.getGender());
            vo.setGenderLabel(genderLabel(child.getGender()));
            vo.setBirthDate(child.getBirthDate());
            vo.setAge(child.getBirthDate() == null ? null
                : Math.max(0, Period.between(child.getBirthDate(), LocalDate.now()).getYears()));
            vo.setChildStatus(child.getStatus());
            vo.setChildStatusLabel(childStatusLabel(child.getStatus()));
        }
        vo.setInstitutionName(institutionName);
        vo.setBindSource(b.getBindSource());
        vo.setBindSourceLabel(bindSourceLabel(b.getBindSource()));
        vo.setIsPrimary("1".equals(b.getIsPrimary()));
        vo.setIsPrimaryLabel("1".equals(b.getIsPrimary()) ? "主监护人" : "普通监护人");
        vo.setStatus(b.getStatus());
        vo.setStatusLabel("1".equals(b.getStatus()) ? "已绑定" : "已解绑");
        vo.setBindAt(b.getBindAt());
        vo.setUnbindAt(b.getUnbindAt());
        vo.setUnbindReason(b.getUnbindReason());
        List<String> permissions = new ArrayList<>();
        if (StrUtil.isNotBlank(b.getPermissionsJson())) {
            try {
                JSONArray arr = JSONUtil.parseArray(b.getPermissionsJson());
                for (Object o : arr) {
                    permissions.add(String.valueOf(o));
                }
            } catch (Exception ignored) {
                permissions.addAll(Arrays.asList("checkin", "observation", "message", "appointment", "sign", "grant", "privacy"));
            }
        } else {
            permissions.addAll(Arrays.asList("checkin", "observation", "message", "appointment", "sign", "grant", "privacy"));
        }
        vo.setPermissions(permissions);
        vo.setPermissionLabels(permissions.stream().map(p -> PERMISSION_LABELS.getOrDefault(p, p)).toList());
        return vo;
    }

    private FocusParentGrantVo toGrantVo(FocusDataShareGrant g, FocusFamilyBinding binding) {
        Map<String, String> names = new HashMap<>();
        FocusParentGrantVo vo = new FocusParentGrantVo();
        vo.setId(g.getId());
        vo.setGrantNo(g.getGrantNo());
        vo.setChildId(g.getChildId());
        FocusChild child = TenantHelper.ignore(() -> childMapper.selectById(g.getChildId()));
        vo.setChildNameMask(child == null ? "**" : maskName(child.getName()));
        vo.setFromTenantId(g.getFromTenantId());
        vo.setFromTenantName(tenantName(names, g.getFromTenantId()));
        vo.setToTenantId(g.getToTenantId());
        vo.setToTenantName(tenantName(names, g.getToTenantId()));
        List<Integer> scopes = parseScopes(g.getScopesJson());
        vo.setScopes(scopes);
        vo.setScopeLabels(scopes.stream().map(s -> SCOPE_LABELS.getOrDefault(s, String.valueOf(s))).toList());
        vo.setShareDays(g.getShareDays());
        vo.setStartTime(g.getStartTime());
        vo.setExpireAt(g.getExpireAt());
        vo.setReceiverConfirmed(g.getReceiverConfirmedAt() != null);
        vo.setReceiverConfirmedAt(g.getReceiverConfirmedAt());
        vo.setRenewCount(g.getRenewCount() == null ? 0 : g.getRenewCount());
        vo.setLastRenewAt(g.getLastRenewAt());
        vo.setPurpose(g.getPurpose());
        vo.setRevokeReason(g.getRevokeReason());
        Date now = new Date();
        String effective = g.getStatus();
        if ("1".equals(effective) && g.getExpireAt() != null && !g.getExpireAt().after(now)) {
            effective = "3";
        }
        vo.setStatus(effective);
        vo.setStatusLabel(grantStatusLabel(effective));
        if ("1".equals(effective) && g.getExpireAt() != null) {
            long remainMs = Math.max(0, g.getExpireAt().getTime() - now.getTime());
            vo.setRemainingDays((int) Math.ceil(remainMs / (double) DAY_MS));
        } else {
            vo.setRemainingDays(0);
        }
        List<Map<String, Object>> accesses = recentAccesses(g.getId(), 5);
        Integer total = jdbcTemplate.queryForObject(
            "select count(*) from focus_data_access_log where grant_id = ? and del_flag = '0'",
            Integer.class, g.getId());
        vo.setAccessCount(total == null ? 0 : total);
        vo.setRecentAccesses(accesses);
        boolean primary = "1".equals(binding.getIsPrimary());
        vo.setIsPrimary(primary);
        vo.setCanOperate(primary && "1".equals(effective));
        int maxRenew = 0;
        if ("1".equals(effective) && g.getStartTime() != null && g.getExpireAt() != null) {
            long used = g.getExpireAt().getTime() - g.getStartTime().getTime();
            int usedDays = (int) Math.ceil(used / (double) DAY_MS);
            maxRenew = Math.max(0, Math.min(30, 30 - usedDays));
        }
        vo.setMaxRenewDays(maxRenew);
        vo.setRenewMaxed(maxRenew <= 0);
        return vo;
    }

    private List<Map<String, Object>> recentAccesses(Long grantId, int limit) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select l.id, l.user_id as userId, l.scope_key as scopeKey, l.access_time as accessTime, "
                + "l.access_desc as accessDesc, u.user_name as userName, u.nick_name as nickName "
                + "from focus_data_access_log l left join sys_user u on u.user_id = l.user_id "
                + "where l.grant_id = ? and l.del_flag = '0' order by l.access_time desc, l.id desc limit " + limit,
            grantId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", row.get("id"));
            m.put("operatorMask", maskOperator(StrUtil.firstNonBlank(
                StrUtil.toStringOrNull(row.get("nickName")), StrUtil.toStringOrNull(row.get("userName")))));
            m.put("scopeKey", row.get("scopeKey"));
            m.put("scopeLabel", accessScopeLabel(StrUtil.toStringOrNull(row.get("scopeKey"))));
            m.put("accessTime", toDate(row.get("accessTime")));
            m.put("accessDesc", row.get("accessDesc"));
            out.add(m);
        }
        return out;
    }

    private Map<String, Object> snapshotGrant(FocusDataShareGrant g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("grantNo", g.getGrantNo());
        m.put("status", g.getStatus());
        m.put("startTime", g.getStartTime());
        m.put("expireAt", g.getExpireAt());
        m.put("renewCount", g.getRenewCount());
        m.put("revokeReason", g.getRevokeReason());
        return m;
    }

    private void auditParent(String tenantId, String action, String objType, String objId, String objName,
                             String beforeJson, String reason) {
        auditParent(tenantId, action, objType, objId, objName, beforeJson, null, reason);
    }

    private void auditParent(String tenantId, String action, String objType, String objId, String objName,
                             String beforeJson, String afterJson, String reason) {
        auditRecorder.recordParent(tenantId, "parent", action, objType, objId, objName,
            beforeJson, afterJson, "1", null, reason);
    }

    private List<Integer> parseScopes(String json) {
        List<Integer> list = new ArrayList<>();
        if (StrUtil.isBlank(json)) {
            return list;
        }
        try {
            JSONArray arr = JSONUtil.parseArray(json);
            for (Object o : arr) {
                if (o != null) {
                    list.add(Integer.valueOf(String.valueOf(o).trim()));
                }
            }
        } catch (Exception ignored) {
            for (String part : json.replace("[", "").replace("]", "").replace("\"", "").split(",")) {
                if (StrUtil.isNotBlank(part)) {
                    try {
                        list.add(Integer.valueOf(part.trim()));
                    } catch (NumberFormatException ignored2) {
                        // ignore
                    }
                }
            }
        }
        list.sort(Integer::compareTo);
        return list;
    }

    private String tenantName(Map<String, String> cache, String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return "未知机构";
        }
        if (cache.containsKey(tenantId)) {
            return cache.get(tenantId);
        }
        List<String> rows = jdbcTemplate.query(
            "select company_name from sys_tenant where tenant_id = ? limit 1",
            (rs, rowNum) -> rs.getString(1), tenantId);
        String name = rows.isEmpty() || StrUtil.isBlank(rows.get(0)) ? "机构 " + tenantId : rows.get(0);
        cache.put(tenantId, name);
        return name;
    }

    private Set<String> readMessageIds(Long guardianId) {
        Set<String> set = RedisUtils.getCacheSet(MSG_READ_PREFIX + guardianId);
        return set == null ? new HashSet<>() : new HashSet<>(set);
    }

    private FocusParentMessageVo message(String id, String type, String typeLabel, String title,
                                         String content, Date time, String link) {
        FocusParentMessageVo m = new FocusParentMessageVo();
        m.setId(id);
        m.setType(type);
        m.setTypeLabel(typeLabel);
        m.setTitle(title);
        m.setContent(content);
        m.setTime(time);
        m.setLink(link);
        m.setRead(false);
        return m;
    }

    private String reasonText(String reason) {
        return reason;
    }

    private String validateTime(String value, String label) {
        String v = StrUtil.trim(value);
        try {
            LocalTime.parse(v, DateTimeFormatter.ofPattern("HH:mm"));
        } catch (DateTimeParseException e) {
            throw new ServiceException(label + "格式应为 HH:mm", 400);
        }
        return v;
    }

    private List<String> scopeLabels(Integer scope) {
        List<String> labels = new ArrayList<>();
        if (scope == null) {
            return labels;
        }
        for (Map.Entry<Integer, String> e : CONSENT_SCOPE_LABELS.entrySet()) {
            if ((scope & e.getKey()) != 0) {
                labels.add(e.getValue());
            }
        }
        return labels;
    }

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) {
            return "**";
        }
        String t = name.trim();
        return t.substring(0, 1) + "**";
    }

    private static String maskPhone(String phone) {
        String digits = digits(phone);
        if (digits.length() < 7) {
            return "****";
        }
        return digits.substring(0, 3) + "****" + digits.substring(digits.length() - 4);
    }

    private static String digits(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String maskOperator(String name) {
        if (StrUtil.isBlank(name)) {
            return "**";
        }
        return name.trim().substring(0, 1) + "**";
    }

    private static String relationLabel(String relation) {
        if (relation == null) {
            return "未填写";
        }
        return switch (relation) {
            case "1" -> "父亲";
            case "2" -> "母亲";
            case "3" -> "祖辈";
            case "4" -> "其他";
            default -> "未填写";
        };
    }

    private static String genderLabel(String gender) {
        if ("1".equals(gender)) {
            return "男";
        }
        if ("2".equals(gender)) {
            return "女";
        }
        return "未知";
    }

    private static String childStatusLabel(String status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case "1" -> "在训";
            case "2" -> "暂停";
            case "3" -> "结案";
            case "4" -> "归档";
            case "0" -> "作废";
            default -> "未知";
        };
    }

    private static String bindSourceLabel(String source) {
        if (source == null) {
            return "邀请码";
        }
        return switch (source) {
            case "2" -> "二维码";
            case "3" -> "治疗师派发";
            default -> "邀请码";
        };
    }

    private static String grantStatusLabel(String status) {
        if ("2".equals(status)) {
            return "已撤销";
        }
        if ("3".equals(status)) {
            return "已过期";
        }
        return "有效";
    }

    private static String consentStatusLabel(String status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case "1" -> "有效";
            case "2" -> "已撤回";
            case "3" -> "已过期";
            case "4" -> "已变更";
            default -> "未知";
        };
    }

    private static String accessScopeLabel(String key) {
        if (key == null) {
            return "授权数据";
        }
        return switch (key) {
            case "timeline" -> "360 时间轴";
            case "detail" -> "详情查看";
            case "1" -> "报告摘要";
            case "2" -> "报告全文";
            case "3" -> "评估数据";
            case "4" -> "计划数据";
            default -> key;
        };
    }

    private static Date toDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Date d) {
            return d;
        }
        if (value instanceof java.time.LocalDateTime ldt) {
            return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        }
        if (value instanceof java.time.LocalDate ld) {
            return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        }
        return null;
    }

    private static String fmtDateTime(Date d) {
        if (d == null) {
            return "";
        }
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
}