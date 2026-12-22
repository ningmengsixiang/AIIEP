package org.dromara.focus.domain.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChildGlobalIndex;
import org.dromara.focus.domain.bo.FocusGlobalIndexDetectBo;
import org.dromara.focus.domain.vo.FocusGlobalIndexCandidateVo;
import org.dromara.focus.mapper.FocusChildGlobalIndexMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 主索引匹配领域服务（DS27 / R29 / AC-61）。
 *
 * <p>匹配键：手机号 + 姓名 + 出生日期三者一致 → 提示疑似重复；
 * 辅助键：监护人姓名、证件尾号4位、区域码 → 仅用于人工复核参考。
 * 命中只写 {@code duplicate_candidate_flag} 并返回脱敏候选，<b>绝不自动合并</b>。</p>
 *
 * <p>匹配哈希采用 HMAC-SHA256（统一盐值，配置项 {@code focus.global-index.hash-salt}），
 * 跨环境使用不同盐值；不落明文拼接键。</p>
 *
 * @author aiep-focus
 */
@Component
@RequiredArgsConstructor
public class GlobalIndexMatchService {

    private static final int CANDIDATE_LIMIT = 50;

    private final FocusChildGlobalIndexMapper globalIndexMapper;
    private final JdbcTemplate jdbcTemplate;

    @Value("${focus.global-index.hash-salt:AiepFocusGlobalIndexHmacSalt2026}")
    private String hashSalt;

    // ==================== 哈希与脱敏 ====================

    /** 姓名匹配哈希（HMAC-SHA256） */
    public String nameHash(String name) {
        return hmac("focus:name:" + normalizeName(name));
    }

    /** 手机号匹配哈希（HMAC-SHA256） */
    public String phoneHash(String phone) {
        return hmac("focus:phone:" + normalizePhone(phone));
    }

    public String normalizeName(String name) {
        return StrUtil.trimToEmpty(name);
    }

    /** 手机号归一化：仅保留数字（匹配与后四位均基于归一化结果） */
    public String normalizePhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < phone.length(); i++) {
            char ch = phone.charAt(i);
            if (Character.isDigit(ch)) {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** 手机号后四位（不足四位返回全部归一化数字） */
    public String phoneTail4(String phone) {
        String digits = normalizePhone(phone);
        if (digits.isEmpty()) {
            return null;
        }
        return digits.length() <= 4 ? digits : digits.substring(digits.length() - 4);
    }

    /** 姓名脱敏：保留首字，其余 * */
    public String maskName(String name) {
        String v = StrUtil.trimToNull(name);
        if (v == null) {
            return null;
        }
        return v.length() == 1 ? "*" : v.charAt(0) + "*".repeat(v.length() - 1);
    }

    /** 手机号脱敏：前 3 位 + **** + 后 4 位 */
    public String maskPhone(String phone) {
        String digits = normalizePhone(phone);
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.length() <= 7) {
            return "*".repeat(digits.length());
        }
        return digits.substring(0, 3) + "****" + digits.substring(digits.length() - 4);
    }

    /** 匹配键完整性校验：姓名 / 手机号 / 出生日期缺一不可，否则 40931 */
    public void requireCompleteMatchKey(String name, String phone, LocalDate birthDate) {
        if (StrUtil.isBlank(normalizeName(name)) || StrUtil.isBlank(normalizePhone(phone)) || birthDate == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MATCH_INCOMPLETE.exception();
        }
    }

    // ==================== 检测 ====================

    /**
     * 匹配键 + 辅助键检测疑似重复（只提示，不合并）。
     */
    public List<FocusGlobalIndexCandidateVo> detect(FocusGlobalIndexDetectBo bo) {
        if (bo == null) {
            throw FocusErrorCode.GLOBAL_INDEX_MATCH_INCOMPLETE.exception();
        }
        requireCompleteMatchKey(bo.getName(), bo.getPhone(), bo.getBirthDate());
        return detectInternal(bo);
    }

    /**
     * 对已有主索引做疑似重复检测（详情页用，自动排除自身）。
     */
    public List<FocusGlobalIndexCandidateVo> detectForIndex(FocusChildGlobalIndex index) {
        if (index == null || StrUtil.isBlank(index.getNameEnc()) || index.getBirthDate() == null) {
            return new ArrayList<>();
        }
        String phone = index.getGuardianPhoneEnc();
        if (StrUtil.isBlank(phone) && StrUtil.isBlank(index.getPhoneHash())) {
            return new ArrayList<>();
        }
        FocusGlobalIndexDetectBo bo = new FocusGlobalIndexDetectBo();
        bo.setName(index.getNameEnc());
        bo.setPhone(phone);
        bo.setBirthDate(index.getBirthDate());
        bo.setGuardianName(index.getGuardianName());
        bo.setGuardianIdTail4(index.getGuardianIdTail4());
        bo.setRegionCode(index.getRegionCode());
        bo.setExcludeId(index.getId());
        if (StrUtil.isBlank(phone)) {
            // 历史数据仅存 phone_hash 时无法重算 HMAC，退化为辅助键候选
            bo.setPhone(null);
            return detectByAssistOnly(bo);
        }
        return detectInternal(bo);
    }

    private List<FocusGlobalIndexCandidateVo> detectInternal(FocusGlobalIndexDetectBo bo) {
        String nameHash = nameHash(bo.getName());
        String phoneHash = phoneHash(bo.getPhone());
        LocalDate birthDate = bo.getBirthDate();
        Long excludeId = bo.getExcludeId();

        List<FocusChildGlobalIndex> exact = globalIndexMapper.selectList(
            Wrappers.<FocusChildGlobalIndex>lambdaQuery()
                .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
                .eq(FocusChildGlobalIndex::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
                .eq(FocusChildGlobalIndex::getStatus, FocusConstants.GLOBAL_INDEX_STATUS_NORMAL)
                .eq(FocusChildGlobalIndex::getNameHash, nameHash)
                .eq(FocusChildGlobalIndex::getPhoneHash, phoneHash)
                .eq(FocusChildGlobalIndex::getBirthDate, birthDate)
                .ne(excludeId != null, FocusChildGlobalIndex::getId, excludeId)
                .orderByDesc(FocusChildGlobalIndex::getId)
                .last("limit " + CANDIDATE_LIMIT));

        Map<Long, FocusGlobalIndexCandidateVo> merged = new LinkedHashMap<>();
        List<Long> matchedIds = new ArrayList<>();
        for (FocusChildGlobalIndex idx : exact) {
            merged.put(idx.getId(), toCandidate(idx, "MATCH_KEY", List.of()));
            matchedIds.add(idx.getId());
        }

        List<FocusChildGlobalIndex> assist = findAssistCandidates(bo, excludeId, merged.keySet());
        List<String> assistKeys = providedAssistKeys(bo);
        for (FocusChildGlobalIndex idx : assist) {
            FocusGlobalIndexCandidateVo candidate = toCandidate(idx, "ASSIST_KEY", assistKeys);
            FocusGlobalIndexCandidateVo existing = merged.get(idx.getId());
            if (existing != null) {
                existing.setMatchType("BOTH");
                existing.getMatchedAssistKeys().addAll(assistKeys);
            } else {
                merged.put(idx.getId(), candidate);
                matchedIds.add(idx.getId());
            }
        }

        markDuplicateCandidateFlags(matchedIds);
        return new ArrayList<>(merged.values());
    }

    private List<FocusGlobalIndexCandidateVo> detectByAssistOnly(FocusGlobalIndexDetectBo bo) {
        List<Long> matchedIds = new ArrayList<>();
        List<FocusGlobalIndexCandidateVo> result = new ArrayList<>();
        List<FocusChildGlobalIndex> assist = findAssistCandidates(bo, bo.getExcludeId(), List.of());
        List<String> assistKeys = providedAssistKeys(bo);
        for (FocusChildGlobalIndex idx : assist) {
            result.add(toCandidate(idx, "ASSIST_KEY", assistKeys));
            matchedIds.add(idx.getId());
        }
        markDuplicateCandidateFlags(matchedIds);
        return result;
    }

    private List<FocusChildGlobalIndex> findAssistCandidates(FocusGlobalIndexDetectBo bo, Long excludeId,
                                                              Collection<Long> excludeIds) {
        if (!assistKeysEnabled()) {
            return new ArrayList<>();
        }
        String guardianName = StrUtil.trimToNull(bo.getGuardianName());
        String idTail4 = StrUtil.trimToNull(bo.getGuardianIdTail4());
        String regionCode = StrUtil.trimToNull(bo.getRegionCode());
        if (guardianName == null && idTail4 == null && regionCode == null) {
            return new ArrayList<>();
        }
        List<Long> excludes = new ArrayList<>();
        if (excludeId != null) {
            excludes.add(excludeId);
        }
        if (excludeIds != null) {
            excludes.addAll(excludeIds);
        }
        return globalIndexMapper.selectList(Wrappers.<FocusChildGlobalIndex>lambdaQuery()
            .eq(FocusChildGlobalIndex::getTenantId, FocusConstants.MASTER_TENANT)
            .eq(FocusChildGlobalIndex::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusChildGlobalIndex::getStatus, FocusConstants.GLOBAL_INDEX_STATUS_NORMAL)
            .eq(guardianName != null, FocusChildGlobalIndex::getGuardianName, guardianName)
            .eq(idTail4 != null, FocusChildGlobalIndex::getGuardianIdTail4, idTail4)
            .eq(regionCode != null, FocusChildGlobalIndex::getRegionCode, regionCode)
            .notIn(CollUtil.isNotEmpty(excludes), FocusChildGlobalIndex::getId, excludes)
            .orderByDesc(FocusChildGlobalIndex::getId)
            .last("limit " + CANDIDATE_LIMIT));
    }

    private List<String> providedAssistKeys(FocusGlobalIndexDetectBo bo) {
        List<String> keys = new ArrayList<>();
        if (StrUtil.isNotBlank(bo.getGuardianName())) {
            keys.add("guardianName");
        }
        if (StrUtil.isNotBlank(bo.getGuardianIdTail4())) {
            keys.add("guardianIdTail4");
        }
        if (StrUtil.isNotBlank(bo.getRegionCode())) {
            keys.add("regionCode");
        }
        return keys;
    }

    /** 命中只置疑似重复标记，绝不自动合并（R29） */
    public void markDuplicateCandidateFlags(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return;
        }
        jdbcTemplate.update(
            "update focus_child_global_index set duplicate_candidate_flag = '1', update_time = now() "
                + "where tenant_id = '000000' and duplicate_candidate_flag = '0' and id in ("
                + String.join(",", distinct.stream().map(String::valueOf).toList()) + ")");
    }

    public boolean assistKeysEnabled() {
        try {
            List<String> values = jdbcTemplate.query(
                "select config_value from sys_config where config_key = ? and tenant_id = ? limit 1",
                (rs, rowNum) -> rs.getString(1),
                FocusConstants.CONFIG_GLOBAL_INDEX_ASSIST_KEYS, FocusConstants.MASTER_TENANT);
            if (CollUtil.isEmpty(values) || StrUtil.isBlank(values.get(0))) {
                return true;
            }
            return !"false".equalsIgnoreCase(values.get(0).trim());
        } catch (Exception e) {
            return true;
        }
    }

    public FocusGlobalIndexCandidateVo toCandidate(FocusChildGlobalIndex idx, String matchType, List<String> assistKeys) {
        FocusGlobalIndexCandidateVo vo = new FocusGlobalIndexCandidateVo();
        vo.setId(idx.getId());
        vo.setGlobalNo(idx.getGlobalNo());
        vo.setNameMask(maskName(idx.getNameEnc()));
        vo.setPhoneTail4(phoneTail4(idx.getGuardianPhoneEnc()));
        vo.setBirthDate(idx.getBirthDate());
        vo.setRegionCode(idx.getRegionCode());
        vo.setStatus(idx.getStatus());
        vo.setGuardianNameMask(maskName(idx.getGuardianName()));
        vo.setGuardianIdTail4(idx.getGuardianIdTail4());
        vo.setMatchType(matchType);
        vo.setMatchedAssistKeys(new ArrayList<>(assistKeys == null ? List.of() : assistKeys));
        vo.setDuplicateCandidateFlag(idx.getDuplicateCandidateFlag());
        return vo;
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            String salt = StrUtil.isBlank(hashSalt) ? "AiepFocusGlobalIndexHmacSalt2026" : hashSalt;
            mac.init(new SecretKeySpec(salt.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new ServiceException("主索引匹配哈希计算失败", 500);
        }
    }
}