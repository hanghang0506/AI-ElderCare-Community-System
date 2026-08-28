package com.example.oldcaresys.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @InjectMocks
    private RateLimitService rateLimitService;

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void fixedWindowAllowsRequestWithinDailyLimit() {
        String key = "email:captcha:day:13800138000:20260819";
        when(stringRedisTemplate.execute(
                any(RedisScript.class), eq(List.of(key)), eq("10"), eq("3600")))
                .thenReturn(List.of(1L, 0L));

        RateLimitService.RateLimitResult result =
                rateLimitService.checkFixedWindow(key, 10, Duration.ofHours(1));

        assertTrue(result.allowed());
        assertEquals(0, result.retryAfterSeconds());
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void fixedWindowRejectsEleventhRequestUntilNextDay() {
        String key = "email:captcha:day:13800138000:20260819";
        when(stringRedisTemplate.execute(
                any(RedisScript.class), eq(List.of(key)), eq("10"), eq("3600")))
                .thenReturn(List.of(0L, 1800L));

        RateLimitService.RateLimitResult result =
                rateLimitService.checkFixedWindow(key, 10, Duration.ofHours(1));

        assertFalse(result.allowed());
        assertEquals(1800, result.retryAfterSeconds());
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void rollsBackDailyQuotaWhenEmailDeliveryFails() {
        String key = "email:captcha:day:13800138000:20260819";

        rateLimitService.rollbackFixedWindow(key);

        verify(stringRedisTemplate).execute(any(RedisScript.class), eq(List.of(key)));
    }
}
