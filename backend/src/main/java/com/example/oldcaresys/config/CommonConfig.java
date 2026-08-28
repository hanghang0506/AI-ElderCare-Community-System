package com.example.oldcaresys.config;

import com.example.oldcaresys.common.JWTInterceptor;
import com.example.oldcaresys.common.RateLimitInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置：注册 JWT 拦截器。
 * 登录、注册、刷新、验证码等 /login/** 路径放行，其余接口都需要 Token。
 */
@Configuration
public class CommonConfig implements WebMvcConfigurer {

    private final JWTInterceptor jwtInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    public CommonConfig(JWTInterceptor jwtInterceptor, RateLimitInterceptor rateLimitInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
        this.rateLimitInterceptor = rateLimitInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 登录、注册先做 IP 限流；验证码 GET 请求会在拦截器内部直接放行。
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/login/v1", "/login/v1/register")
                .order(0);

        // JWT 身份认证继续保护除 /login/** 之外的所有业务接口。
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")          // 拦截所有请求
                .excludePathPatterns(
                        "/login/**",
                        // OpenAPI JSON 和 Swagger UI 必须先放行，再在 UI 内填 Bearer Token 调试业务接口。
                        "/v3/api-docs/**", "/v3/api-docs.yaml",
                        "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/favicon.ico")
                .order(1);
    }
}
