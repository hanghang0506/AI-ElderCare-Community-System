package com.example.oldcaresys.common;

import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.util.AudienceUtils;
import com.example.oldcaresys.util.JwtUtil;
import com.example.oldcaresys.util.RedisUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JWTInterceptorTest {

    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @InjectMocks
    private JWTInterceptor interceptor;

    @AfterEach
    void clearAudience() {
        AudienceUtils.remove();
    }

    @Test
    void rejectsTokenIssuedBeforePasswordChange() throws Exception {
        DecodedJWT jwt = accessToken(1_000L);
        when(redisUtil.getString(RedisKey.tokenValidAfter(1L))).thenReturn("2000");

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertFalse(allowed);
        verify(response).setStatus(401);
    }

    @Test
    void acceptsTokenIssuedAfterPasswordChange() throws Exception {
        DecodedJWT jwt = accessToken(3_000L);
        Claim phoneClaim = stringClaim("13800138000");
        Claim roleClaim = stringClaim("MEMBER");
        when(jwt.getClaim("phone")).thenReturn(phoneClaim);
        when(jwt.getClaim("role")).thenReturn(roleClaim);
        when(redisUtil.getString(RedisKey.tokenValidAfter(1L))).thenReturn("2000");

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertTrue(allowed);
        assertEquals(1L, AudienceUtils.get().getId());
        assertEquals("MEMBER", AudienceUtils.get().getRole());
    }

    @Test
    void rejectsExistingTokenImmediatelyAfterMemberIsDisabled() throws Exception {
        DecodedJWT jwt = mock(DecodedJWT.class);
        Claim typeClaim = stringClaim("access");
        Claim userIdClaim = longClaim(1L);
        when(request.getHeader("Authorization")).thenReturn("Bearer access-token");
        when(jwtUtil.verifyToken("access-token")).thenReturn(jwt);
        when(jwt.getClaim("type")).thenReturn(typeClaim);
        when(jwt.getClaim("userId")).thenReturn(userIdClaim);
        when(redisUtil.hasKey(RedisKey.userDisabled(1L))).thenReturn(true);

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertFalse(allowed);
        verify(response).setStatus(401);
    }

    private DecodedJWT accessToken(long issuedAtMs) {
        DecodedJWT jwt = mock(DecodedJWT.class);
        Claim typeClaim = stringClaim("access");
        Claim userIdClaim = longClaim(1L);
        Claim issuedAtMsClaim = longClaim(issuedAtMs);

        when(request.getHeader("Authorization")).thenReturn("Bearer access-token");
        when(jwtUtil.verifyToken("access-token")).thenReturn(jwt);
        when(jwt.getId()).thenReturn("jti-1");
        when(jwt.getClaim("type")).thenReturn(typeClaim);
        when(jwt.getClaim("userId")).thenReturn(userIdClaim);
        when(jwt.getClaim(JwtUtil.CLAIM_ISSUED_AT_MS)).thenReturn(issuedAtMsClaim);
        org.mockito.Mockito.lenient()
                .when(redisUtil.hasKey(RedisKey.tokenBlacklist("jti-1")))
                .thenReturn(false);
        return jwt;
    }

    private Claim stringClaim(String value) {
        Claim claim = mock(Claim.class);
        when(claim.asString()).thenReturn(value);
        return claim;
    }

    private Claim longClaim(Long value) {
        Claim claim = mock(Claim.class);
        when(claim.asLong()).thenReturn(value);
        return claim;
    }
}
