package org.dromara.focus.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 家长端 H5 接口拦截器注册（/api/parent/** 已从机构 Sa-Token 拦截器排除）。
 *
 * @author aiep-focus
 */
@Configuration
@RequiredArgsConstructor
public class ParentWebConfig implements WebMvcConfigurer {

    private final ParentAuthInterceptor parentAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(parentAuthInterceptor)
            .addPathPatterns("/api/parent/**")
            .excludePathPatterns("/api/parent/auth/send-code", "/api/parent/auth/login");
    }
}