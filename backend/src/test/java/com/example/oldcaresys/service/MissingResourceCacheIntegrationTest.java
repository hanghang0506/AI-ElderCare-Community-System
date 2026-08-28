package com.example.oldcaresys.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 使用真实 Redis 验证活动、套餐负缓存的 Key 和 5 分钟 TTL。 */
@SpringBootTest
class MissingResourceCacheIntegrationTest {

    private static final long MISSING_ID = 987654321L;
    private static final String ACTIVITY_KEY =
            "eldercare:cache:v2:miss:activity::" + MISSING_ID;
    private static final String PACKAGE_KEY =
            "eldercare:cache:v2:miss:appointmentPackage::" + MISSING_ID;

    @Autowired
    private MissingResourceCacheService missingResourceCacheService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @AfterEach
    void clearTestKeys() {
        stringRedisTemplate.delete(ACTIVITY_KEY);
        stringRedisTemplate.delete(PACKAGE_KEY);
    }

    @Test
    void missingMarkersUseFiveMinuteTtlAndCanBeCleared() {
        missingResourceCacheService.markActivityMissing(MISSING_ID);
        missingResourceCacheService.markPackageMissing(MISSING_ID);

        assertTrue(missingResourceCacheService.isActivityMissing(MISSING_ID));
        assertTrue(missingResourceCacheService.isPackageMissing(MISSING_ID));
        assertFiveMinuteTtl(ACTIVITY_KEY);
        assertFiveMinuteTtl(PACKAGE_KEY);

        missingResourceCacheService.clearActivityMissing(MISSING_ID);
        missingResourceCacheService.clearPackageMissing(MISSING_ID);
        assertEquals(Boolean.FALSE, stringRedisTemplate.hasKey(ACTIVITY_KEY));
        assertEquals(Boolean.FALSE, stringRedisTemplate.hasKey(PACKAGE_KEY));
    }

    private void assertFiveMinuteTtl(String redisKey) {
        Long ttlSeconds = stringRedisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
        assertNotNull(ttlSeconds);
        // 给测试执行保留少量时间误差，真实配置值仍是固定 300 秒。
        assertTrue(ttlSeconds >= 290 && ttlSeconds <= 300);
    }
}
