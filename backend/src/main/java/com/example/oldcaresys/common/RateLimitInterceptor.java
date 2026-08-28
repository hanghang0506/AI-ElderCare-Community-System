package com.example.oldcaresys.common;

import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.service.RateLimitService;
import com.example.oldcaresys.service.RateLimitService.RateLimitResult;
import com.example.oldcaresys.util.ClientIpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * 登录、注册接口 IP 限流拦截器。
 * GET /login/v1 是图形验证码接口，本阶段不在这里限流，验证码限流留在阶段 14。
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final String LOGIN_PATH = "/login/v1";
    private static final String REGISTER_PATH = "/login/v1/register";

    private final RateLimitService rateLimitService;

    public RateLimitInterceptor(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // /login/v1 同时承载 GET 验证码和 POST 登录，只限制 POST 登录请求。
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI().substring(request.getContextPath().length());
        String clientIp = ClientIpUtil.getClientIp(request);

        if (LOGIN_PATH.equals(path)) {
            checkLimit(RedisKey.rateLimit("login:ip", clientIp), 6, Duration.ofMinutes(1),
                    "登录请求过于频繁，请稍后重试");
        } else if (REGISTER_PATH.equals(path)) {
            checkLimit(RedisKey.rateLimit("register:ip", clientIp), 5, Duration.ofHours(1),
                    "注册请求过于频繁，请稍后重试");
        }
        return true;
    }

    private void checkLimit(String key, int limit, Duration window, String message) {
        RateLimitResult result = rateLimitService.check(key, limit, window);
        if (!result.allowed()) {
            throw new RateLimitException(message, result.retryAfterSeconds());
        }
    }
}
