package com.example.oldcaresys.util;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.service.SysConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtUtilTest {

    @Test
    void accessTokenContainsMillisecondIssuedAt() {
        SysConfigService sysConfigService = mock(SysConfigService.class);
        when(sysConfigService.getLong(SysConfigKey.ACCESS_TOKEN_EXPIRE_HOURS)).thenReturn(2L);
        JwtUtil jwtUtil = jwtUtil(sysConfigService);

        long before = System.currentTimeMillis();
        String token = jwtUtil.createToken(1L, "13800138000", "MEMBER");
        long after = System.currentTimeMillis();

        DecodedJWT jwt = jwtUtil.verifyToken(token);
        Long issuedAtMs = jwt.getClaim(JwtUtil.CLAIM_ISSUED_AT_MS).asLong();

        assertNotNull(issuedAtMs);
        assertTrue(issuedAtMs >= before && issuedAtMs <= after);
    }

    @Test
    void tokenExpiryUsesSystemConfig() {
        SysConfigService sysConfigService = mock(SysConfigService.class);
        when(sysConfigService.getLong(SysConfigKey.ACCESS_TOKEN_EXPIRE_HOURS)).thenReturn(3L);
        when(sysConfigService.getLong(SysConfigKey.REFRESH_TOKEN_EXPIRE_DAYS)).thenReturn(9L);
        JwtUtil jwtUtil = jwtUtil(sysConfigService);

        DecodedJWT access = jwtUtil.verifyToken(jwtUtil.createToken(1L, "13800138000", "MEMBER"));
        DecodedJWT refresh = jwtUtil.verifyToken(jwtUtil.createRefreshToken(1L, "13800138000", "MEMBER"));

        long accessSeconds = Duration.between(access.getIssuedAt().toInstant(),
                access.getExpiresAt().toInstant()).getSeconds();
        long refreshSeconds = Duration.between(refresh.getIssuedAt().toInstant(),
                refresh.getExpiresAt().toInstant()).getSeconds();
        assertTrue(Math.abs(accessSeconds - Duration.ofHours(3).getSeconds()) <= 1);
        assertTrue(Math.abs(refreshSeconds - Duration.ofDays(9).getSeconds()) <= 1);
    }

    private JwtUtil jwtUtil(SysConfigService sysConfigService) {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "test-secret-for-jwt-unit-test");
        ReflectionTestUtils.setField(jwtUtil, "sysConfigService", sysConfigService);
        return jwtUtil;
    }
}
