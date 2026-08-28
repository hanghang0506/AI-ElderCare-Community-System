package com.example.oldcaresys.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.service.SysConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * JWT 工具类：签发和校验 Token（java-jwt 4.6.0）。
 * Token 有效期由 sys_config 动态读取，Token 携带 userId、phone、role、jti、type。
 */
@Component
public class JwtUtil {

    /** 毫秒级签发时间，用于密码修改后只拒绝旧 Token */
    public static final String CLAIM_ISSUED_AT_MS = "issuedAtMs";

    @Value("${jwt.secret}")
    private String secret;

    @Autowired
    private SysConfigService sysConfigService;

    /** 签发 Access Token */
    public String createToken(Long userId, String phone, String role) {
        Instant issuedAt = Instant.now();
        long expireHours = sysConfigService.getLong(SysConfigKey.ACCESS_TOKEN_EXPIRE_HOURS);
        return JWT.create()
                .withJWTId(UUID.randomUUID().toString())   // jti：后续 Token 黑名单用
                .withClaim("userId", userId)               // 用户 ID
                .withClaim("phone", phone)                 // 手机号
                .withClaim("role", role)                   // 角色：MEMBER/ADMIN
                .withClaim("type", "access")               // Token 类型：区分 Access/Refresh
                .withClaim(CLAIM_ISSUED_AT_MS, issuedAt.toEpochMilli()) // 毫秒级签发时间
                .withIssuedAt(issuedAt)                    // 标准 JWT 签发时间
                .withIssuer("eldercare")                   // 颁发者
                .withSubject("登录")                        // 主题
                .withExpiresAt(issuedAt.plus(expireHours, ChronoUnit.HOURS)) // 过期时间
                .sign(Algorithm.HMAC256(secret));          // 用 jwt.secret 签名
    }

    /** 签发 Refresh Token，用于刷新 Access Token */
    public String createRefreshToken(Long userId, String phone, String role) {
        Instant issuedAt = Instant.now();
        long expireDays = sysConfigService.getLong(SysConfigKey.REFRESH_TOKEN_EXPIRE_DAYS);
        return JWT.create()
                .withJWTId(UUID.randomUUID().toString())   // jti：后续 Token 黑名单用
                .withClaim("userId", userId)               // 用户 ID
                .withClaim("phone", phone)                 // 手机号
                .withClaim("role", role)                   // 角色：MEMBER/ADMIN
                .withClaim("type", "refresh")              // Token 类型：Refresh
                .withClaim(CLAIM_ISSUED_AT_MS, issuedAt.toEpochMilli()) // 毫秒级签发时间
                .withIssuedAt(issuedAt)                    // 标准 JWT 签发时间
                .withIssuer("eldercare")                   // 颁发者
                .withSubject("刷新令牌")                    // 主题
                .withExpiresAt(issuedAt.plus(expireDays, ChronoUnit.DAYS)) // 按系统配置计算过期时间
                .sign(Algorithm.HMAC256(secret));          // 用 jwt.secret 签名
    }

    /** 校验 Token：签名错误、过期、非法 token 都会抛异常 */
    public DecodedJWT verifyToken(String token) {
        JWTVerifier verifier = JWT.require(Algorithm.HMAC256(secret)).build();
        return verifier.verify(token);
    }

    /** 校验 Refresh Token：先验签，再确认 type 必须是 refresh */
    public DecodedJWT verifyRefreshToken(String token) {
        DecodedJWT jwt = verifyToken(token);
        if (!"refresh".equals(jwt.getClaim("type").asString())) {
            throw new com.auth0.jwt.exceptions.JWTVerificationException("不是有效的 Refresh Token");
        }
        return jwt;
    }

    /**
     * 读取 Token 自身已签名的过期时间，保证数据库记录与 JWT 的 exp 完全一致。
     */
    public LocalDateTime getExpireTime(String token) {
        DecodedJWT jwt = verifyToken(token);
        return LocalDateTime.ofInstant(jwt.getExpiresAt().toInstant(), ZoneId.systemDefault());
    }
}
