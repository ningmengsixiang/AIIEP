package org.dromara.focus.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 家长端 H5 接口拦截器注册（/api/parent/** 已从机构 Sa-Token 拦截器排除）。
 *
 * <p>T32：家庭任务示范 / 打卡媒体本地只读静态映射 {@code /api/media/**}（文件名 UUID 不可猜测）。</p>
 *
 * @author aiep-focus
 */
@Configuration
@RequiredArgsConstructor
public class ParentWebConfig implements WebMvcConfigurer {

    private final ParentAuthInterceptor parentAuthInterceptor;

    @Value("${focus.media.dir:${user.home}/.aiep-focus/media}")
    private String mediaDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(parentAuthInterceptor)
            .addPathPatterns("/api/parent/**")
            .excludePathPatterns("/api/parent/auth/send-code", "/api/parent/auth/login",
                "/api/parent/screen/analysis-callback", "/api/parent/screen-video/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(mediaDir).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/api/media/**").addResourceLocations(location);
    }
}
