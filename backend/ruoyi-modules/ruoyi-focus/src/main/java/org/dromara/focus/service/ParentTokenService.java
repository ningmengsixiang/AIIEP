package org.dromara.focus.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.mapper.FocusFamilyGuardianMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 家长端独立 token（F17.1 / SDD 家长端独立 token，不与管理端互通）。
 *
 * <p>token 使用随机不可猜测串，仅存于 Redis 映射 guardianId，默认 7 天有效；
 * 与 Sa-Token / 机构账号体系完全隔离。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class ParentTokenService {

    private static final String TOKEN_PREFIX = "focus:parent:token:";
    private static final String BEARER = "Bearer ";

    private final FocusFamilyGuardianMapper guardianMapper;

    @Value("${focus.parent.token.ttl-hours:168}")
    private long ttlHours;

    @Value("${focus.parent.sms.expose-code:false}")
    private boolean exposeCode;

    public long ttlSeconds() {
        return Math.max(1, ttlHours) * 3600L;
    }

    public String issue(Long guardianId) {
        String token = "pt_" + IdUtil.fastSimpleUUID();
        // 固定写全局键：家长端请求无租户上下文，若携带 clientid 登录会被 Redisson 自动加租户前缀
        TenantHelper.ignore(() -> RedisUtils.setCacheObject(TOKEN_PREFIX + token, String.valueOf(guardianId),
            Duration.ofHours(Math.max(1, ttlHours))));
        return token;
    }

    public void revoke(String authorization) {
        String token = extractToken(authorization);
        if (StrUtil.isNotBlank(token)) {
            TenantHelper.ignore(() -> RedisUtils.deleteObject(TOKEN_PREFIX + token));
        }
    }

    /** 解析 Authorization 并校验家长账号状态；无效 / 注销抛 401 / 40305 */
    public FocusFamilyGuardian requireGuardian(String authorization) {
        String token = extractToken(authorization);
        if (StrUtil.isBlank(token)) {
            throw new ServiceException("请先登录家长端", 401);
        }
        String raw = TenantHelper.ignore(() -> RedisUtils.getCacheObject(TOKEN_PREFIX + token));
        if (StrUtil.isBlank(raw)) {
            throw new ServiceException("登录已失效，请重新登录", 401);
        }
        Long guardianId;
        try {
            guardianId = Long.valueOf(raw);
        } catch (NumberFormatException e) {
            TenantHelper.ignore(() -> RedisUtils.deleteObject(TOKEN_PREFIX + token));
            throw new ServiceException("登录已失效，请重新登录", 401);
        }
        FocusFamilyGuardian guardian = TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (guardian == null || !"1".equals(guardian.getStatus())) {
            TenantHelper.ignore(() -> RedisUtils.deleteObject(TOKEN_PREFIX + token));
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return guardian;
    }

    public String extractToken(String authorization) {
        if (StrUtil.isBlank(authorization)) {
            return null;
        }
        String v = authorization.trim();
        if (v.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            v = v.substring(BEARER.length()).trim();
        }
        return StrUtil.isBlank(v) ? null : v;
    }

    public boolean exposeCode() {
        return exposeCode;
    }
}