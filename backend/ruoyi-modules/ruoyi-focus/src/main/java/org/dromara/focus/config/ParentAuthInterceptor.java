package org.dromara.focus.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.service.ParentTokenService;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 家长端接口鉴权拦截器：仅守护 /api/parent/**，排除匿名登录与发送验证码。
 * 通过后将 guardianId 写入请求属性，供 Controller 读取。
 *
 * @author aiep-focus
 */
@Component
@RequiredArgsConstructor
public class ParentAuthInterceptor implements HandlerInterceptor {

    public static final String GUARDIAN_ID_ATTR = "focus.parent.guardianId";

    private final ParentTokenService parentTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        FocusFamilyGuardian guardian = parentTokenService.requireGuardian(request.getHeader("Authorization"));
        request.setAttribute(GUARDIAN_ID_ATTR, guardian.getId());
        return true;
    }
}