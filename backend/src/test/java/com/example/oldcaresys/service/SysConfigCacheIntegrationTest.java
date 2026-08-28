package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.SysConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 使用本机 Redis 和 MySQL 验证系统配置 Cache Aside 完整链路。 */
@SpringBootTest
class SysConfigCacheIntegrationTest {

    private static final String CONFIG_KEY = SysConfigKey.REGISTER_BONUS_POINTS;
    private static final String REDIS_CONFIG_KEY = "eldercare:cache:v2:sysConfig::" + CONFIG_KEY;
    private static final String REDIS_LIST_KEY = "eldercare:cache:v2:sysConfigList::all";

    @Autowired
    private SysConfigService sysConfigService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @BeforeEach
    @AfterEach
    void clearTestCache() {
        // 只清理本测试涉及的业务缓存，不影响验证码、JWT 黑名单和限流数据。
        stringRedisTemplate.delete(REDIS_CONFIG_KEY);
        stringRedisTemplate.delete(REDIS_LIST_KEY);
    }

    @Test
    void queryPopulatesRedisAndUpdateEvictsRelatedCaches() {
        SysConfig first = sysConfigService.getByKey(CONFIG_KEY);
        SysConfig second = sysConfigService.getByKey(CONFIG_KEY);
        sysConfigService.list();

        assertEquals(first.getConfigValue(), second.getConfigValue());
        assertTrue(Boolean.TRUE.equals(stringRedisTemplate.hasKey(REDIS_CONFIG_KEY)));
        assertTrue(Boolean.TRUE.equals(stringRedisTemplate.hasKey(REDIS_LIST_KEY)));

        Long ttlSeconds = stringRedisTemplate.getExpire(REDIS_CONFIG_KEY, TimeUnit.SECONDS);
        assertNotNull(ttlSeconds);
        // 系统配置现在按每个 Key 独立生成 60～70 分钟 TTL，避免同一批缓存集中失效。
        assertTrue(ttlSeconds >= TimeUnit.MINUTES.toSeconds(59)
                && ttlSeconds <= TimeUnit.MINUTES.toSeconds(70));

        String rawJson = stringRedisTemplate.opsForValue().get(REDIS_CONFIG_KEY);
        assertNotNull(rawJson);
        assertTrue(rawJson.contains(CONFIG_KEY));

        // 写回相同值，不改变测试数据库业务数据，只验证事务提交后的缓存失效。
        SysConfig update = new SysConfig();
        update.setConfigKey(CONFIG_KEY);
        update.setConfigValue(first.getConfigValue());
        sysConfigService.update(update);

        assertFalse(Boolean.TRUE.equals(stringRedisTemplate.hasKey(REDIS_CONFIG_KEY)));
        assertFalse(Boolean.TRUE.equals(stringRedisTemplate.hasKey(REDIS_LIST_KEY)));
    }
}
