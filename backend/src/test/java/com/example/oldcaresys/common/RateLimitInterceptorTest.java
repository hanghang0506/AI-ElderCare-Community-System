package com.example.oldcaresys.common;

import com.example.oldcaresys.service.RateLimitService;
import com.example.oldcaresys.service.RateLimitService.RateLimitResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitInterceptorTest {

    @Mock
    private RateLimitService rateLimitService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @InjectMocks
    private RateLimitInterceptor interceptor;

    @Test
    void allowsLoginWithinSixRequestsPerMinute() {
        mockPostRequest("/login/v1", "127.0.0.1");
        when(rateLimitService.check("rl:login:ip:127.0.0.1", 6, Duration.ofMinutes(1)))
                .thenReturn(new RateLimitResult(true, 0));

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(rateLimitService).check("rl:login:ip:127.0.0.1", 6, Duration.ofMinutes(1));
    }

    @Test
    void rejectsSeventhLoginAndReturnsRetrySeconds() {
        mockPostRequest("/login/v1", "127.0.0.1");
        when(rateLimitService.check("rl:login:ip:127.0.0.1", 6, Duration.ofMinutes(1)))
                .thenReturn(new RateLimitResult(false, 38));

        RateLimitException exception = assertThrows(RateLimitException.class,
                () -> interceptor.preHandle(request, response, new Object()));

        assertEquals(429, exception.getCode());
        assertEquals(38, exception.getRetryAfterSeconds());
    }

    @Test
    void registerUsesFiveRequestsPerHourAndIndependentKey() {
        mockPostRequest("/login/v1/register", "10.0.0.8");
        when(rateLimitService.check("rl:register:ip:10.0.0.8", 5, Duration.ofHours(1)))
                .thenReturn(new RateLimitResult(true, 0));

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(rateLimitService).check("rl:register:ip:10.0.0.8", 5, Duration.ofHours(1));
    }

    private void mockPostRequest(String uri, String remoteAddress) {
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn(uri);
        when(request.getContextPath()).thenReturn("");
        when(request.getRemoteAddr()).thenReturn(remoteAddress);
    }
}
