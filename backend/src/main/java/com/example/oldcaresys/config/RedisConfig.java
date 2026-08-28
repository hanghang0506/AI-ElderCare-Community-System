package com.example.oldcaresys.config;

import com.example.oldcaresys.common.constant.CacheName;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.springframework.cache.CacheManager;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import lombok.extern.slf4j.Slf4j;

/**
 * Redis 配置：自定义 JSON 序列化器、RedisTemplate 和 Spring Cache 缓存管理器。
 */
@Configuration
@Slf4j
public class RedisConfig implements CachingConfigurer {

    /**
     * 自定义 JSON 序列化器。
     * value 使用 JSON 存储，避免默认 JDK 序列化后 Redis 里是不可读的字节数组。
     */
    @Bean
    public JacksonJsonRedisSerializer<Object> jackson2JsonRedisSerializer() {
        PolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType(Object.class)
                .build();

        JsonMapper.Builder builder = JsonMapper.builder();
        builder.changeDefaultVisibility(vc -> vc
                .withFieldVisibility(JsonAutoDetect.Visibility.ANY)
                .withGetterVisibility(JsonAutoDetect.Visibility.ANY)
                .withSetterVisibility(JsonAutoDetect.Visibility.ANY)
                .withCreatorVisibility(JsonAutoDetect.Visibility.ANY)
                .withIsGetterVisibility(JsonAutoDetect.Visibility.ANY));
        builder.activateDefaultTyping(ptv, DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);
        builder.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        return new JacksonJsonRedisSerializer<>(builder.build(), Object.class);
    }

    /**
     * Spring Cache 缓存管理器。
     * 不同业务按变化频率设置 TTL，并为普通数据加入每次写入随机抖动；
     * 这样同一时间回填的大量 Key 不会在同一秒集中失效。
     */
    @Bean
    public CacheManager redisCacheManager(RedisConnectionFactory connectionFactory,
                                          JacksonJsonRedisSerializer<Object> valueSerializer) {
        RedisCacheWriter cacheWriter = RedisCacheWriter.nonLockingRedisCacheWriter(connectionFactory);
        RedisCacheConfiguration cacheConfig = RedisCacheConfiguration.defaultCacheConfig()
                // v2 隔离旧版序列化数据；Token、验证码和限流 Key 不属于 Spring Cache，不受影响。
                .computePrefixWith(cacheName -> "eldercare:cache:v2:" + cacheName + "::")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer))
                .disableCachingNullValues()
                // 未单独登记的后续缓存默认 30～35 分钟，而不是所有 Key 固定 30 分钟。
                .entryTtl(jitteredTtl(Duration.ofMinutes(30), Duration.ofMinutes(5)));
        return RedisCacheManager.builder(cacheWriter)
                .cacheDefaults(cacheConfig)
                .withInitialCacheConfigurations(Map.ofEntries(
                        Map.entry(CacheName.SYS_CONFIG,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(60), Duration.ofMinutes(10)))),
                        Map.entry(CacheName.SYS_CONFIG_LIST,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(30), Duration.ofMinutes(5)))),
                        Map.entry(CacheName.ACTIVITY_LIST,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(10), Duration.ofMinutes(2)))),
                        Map.entry(CacheName.ACTIVITY_DETAIL,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(15), Duration.ofMinutes(3)))),
                        Map.entry(CacheName.APPOINTMENT_PACKAGE_LIST,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(30), Duration.ofMinutes(5)))),
                        Map.entry(CacheName.APPOINTMENT_PACKAGE_DETAIL,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofMinutes(45), Duration.ofMinutes(10)))),
                        // 仪表盘允许约 30～40 秒延迟，不沿用分钟级热点缓存。
                        Map.entry(CacheName.DASHBOARD_SUMMARY,
                                cacheConfig.entryTtl(jitteredTtl(Duration.ofSeconds(30), Duration.ofSeconds(10)))),
                        // 负缓存必须短暂：5 分钟后允许重新查库，避免长期误判刚新增的数据。
                        Map.entry(CacheName.ACTIVITY_MISSING,
                                cacheConfig.entryTtl(Duration.ofMinutes(5))),
                        Map.entry(CacheName.APPOINTMENT_PACKAGE_MISSING,
                                cacheConfig.entryTtl(Duration.ofMinutes(5)))))
                // 事务提交后再执行缓存写入/删除，降低数据库与缓存产生脏数据的概率。
                .transactionAware()
                .build();
    }

    /**
     * 返回按“基础时间 + 随机抖动”计算 TTL 的函数。
     * 函数在每个缓存值写入 Redis 时执行，而不是在项目启动时只随机一次。
     */
    private RedisCacheWriter.TtlFunction jitteredTtl(Duration base, Duration jitter) {
        long baseMillis = base.toMillis();
        long jitterMillis = jitter.toMillis();
        return (key, value) -> Duration.ofMillis(baseMillis
                + ThreadLocalRandom.current().nextLong(jitterMillis + 1));
    }

    /**
     * 单个缓存值损坏时按缓存未命中处理，并删除坏 Key，让本次请求自动回源数据库。
     * Redis 缓存异常不应让套餐、活动等核心查询直接返回 500。
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("缓存读取失败，已按未命中处理并清理坏Key，cache={} key={} exceptionType={}",
                        cache.getName(), key, exception.getClass().getSimpleName());
                try {
                    cache.evict(key);
                } catch (RuntimeException evictError) {
                    log.warn("缓存坏Key清理失败，cache={} key={} exceptionType={}",
                            cache.getName(), key, evictError.getClass().getSimpleName());
                }
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                log.warn("缓存写入失败，数据库结果仍正常返回，cache={} key={} exceptionType={}",
                        cache.getName(), key, exception.getClass().getSimpleName());
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                log.warn("缓存删除失败，cache={} key={} exceptionType={}",
                        cache.getName(), key, exception.getClass().getSimpleName());
            }

            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                log.warn("缓存清空失败，cache={} exceptionType={}",
                        cache.getName(), exception.getClass().getSimpleName());
            }
        };
    }

    /**
     * RedisTemplate：key 用字符串序列化，value 用 JSON 序列化。
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory,
                                                       JacksonJsonRedisSerializer<Object> valueSerializer) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        redisTemplate.setValueSerializer(valueSerializer);

        StringRedisSerializer keySerializer = new StringRedisSerializer();
        redisTemplate.setKeySerializer(keySerializer);
        redisTemplate.setHashKeySerializer(keySerializer);
        redisTemplate.setHashValueSerializer(valueSerializer);

        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }
}
