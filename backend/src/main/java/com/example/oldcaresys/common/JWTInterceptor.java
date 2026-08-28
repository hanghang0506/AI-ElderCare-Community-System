package com.example.oldcaresys.common;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.util.AudienceUtils;
import com.example.oldcaresys.util.JwtUtil;
import com.example.oldcaresys.util.RedisUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器：校验 Authorization 头里的 Access Token，
 * 检查 Token 黑名单，并把当前用户写入 ThreadLocal。
 */
@Component
public class JWTInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RedisUtil redisUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        if (token == null || token.isBlank()) {
            response.setStatus(401);   // 未携带 Token
            return false;
        }
        // 兼容前端传 "Bearer xxx" 的格式
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        try {
            DecodedJWT jwt = jwtUtil.verifyToken(token);

            // Access Token 才允许访问，Refresh Token 只能走刷新接口
            if (!"access".equals(jwt.getClaim("type").asString())) {
                response.setStatus(401);
                return false;
            }

            Long userId = jwt.getClaim("userId").asLong();
            if (userId == null) {
                response.setStatus(401);
                return false;
            }
            // 管理员禁用会员后写入永久 Key，已有 Access Token 从下一次请求起立即失效。
            if (redisUtil.hasKey(RedisKey.userDisabled(userId))) {
                response.setStatus(401);
                return false;
            }
            // 单 Token 黑名单：主动登出后只让当前 Access Token 失效
            if (redisUtil.hasKey(RedisKey.tokenBlacklist(jwt.getId()))) {
                response.setStatus(401);
                return false;
            }

            // 密码修改时间线：旧 Token 失效，修改密码后重新登录的新 Token 正常使用
            String validAfterValue = redisUtil.getString(RedisKey.tokenValidAfter(userId));
            if (validAfterValue != null) {
                Long issuedAtMs = jwt.getClaim(JwtUtil.CLAIM_ISSUED_AT_MS).asLong();
                long validAfterMs = Long.parseLong(validAfterValue);
                // 兼容修改前签发、尚未携带 issuedAtMs 声明的旧 Token：直接判定失效
                if (issuedAtMs == null || issuedAtMs <= validAfterMs) {
                    response.setStatus(401);
                    return false;
                }
            }

            // 把用户信息存进 ThreadLocal，业务层用 AudienceUtils.get() 拿当前用户
            User user = new User();
            user.setId(userId);
            user.setPhone(jwt.getClaim("phone").asString());
            user.setRole(jwt.getClaim("role").asString());
            AudienceUtils.save(user);
        } catch (Exception e) {
            response.setStatus(401);   // 签名错误 / 过期 / 非法 Token
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 请求结束清理 ThreadLocal，防止线程复用串数据
        AudienceUtils.remove();
    }
}
