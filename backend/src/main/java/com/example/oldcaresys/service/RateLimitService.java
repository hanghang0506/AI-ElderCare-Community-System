package com.example.oldcaresys.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Redis 滑动窗口限流服务。
 *
 * ZSet 的 score 保存请求时间戳，member 使用 UUID 保证并发请求不互相覆盖。
 * 清理旧记录、统计次数和写入本次请求全部放在 Lua 中原子执行，避免并发超限。
 */
@Service
public class RateLimitService {

    private static final String SLIDING_WINDOW_LUA = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local member = ARGV[4]

            redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
            local count = redis.call('ZCARD', key)

            if count >= limit then
                local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
                local retryAfter = 1
                if oldest[2] then
                    retryAfter = math.ceil((tonumber(oldest[2]) + window - now) / 1000)
                end
                redis.call('EXPIRE', key, math.ceil(window / 1000) + 1)
                return {0, math.max(retryAfter, 1)}
            end

            redis.call('ZADD', key, now, member)
            redis.call('EXPIRE', key, math.ceil(window / 1000) + 1)
            return {1, 0}
            """;

    /**
     * 固定窗口计数脚本：适用于“同一手机号每天最多 10 次”这类自然日规则。
     * 计数、判断和首次设置 TTL 在 Redis 内一次完成，避免并发请求突破上限。
     */
    private static final String FIXED_WINDOW_LUA = """
            local key = KEYS[1]
            local limit = tonumber(ARGV[1])
            local ttl = tonumber(ARGV[2])
            local current = tonumber(redis.call('GET', key) or '0')

            if current >= limit then
                local retryAfter = redis.call('TTL', key)
                if retryAfter < 1 then
                    retryAfter = 1
                end
                return {0, retryAfter}
            end

            current = redis.call('INCR', key)
            if current == 1 then
                redis.call('EXPIRE', key, ttl)
            end
            return {1, 0}
            """;

    /** 邮件发送失败时撤销刚才占用的每日发送次数。 */
    private static final String ROLLBACK_FIXED_WINDOW_LUA = """
            local key = KEYS[1]
            local current = tonumber(redis.call('GET', key) or '0')
            if current <= 1 then
                redis.call('DEL', key)
            else
                redis.call('DECR', key)
            end
            return 1
            """;

    @SuppressWarnings("rawtypes")
    private static final DefaultRedisScript<List> SLIDING_WINDOW_SCRIPT =
            new DefaultRedisScript<>(SLIDING_WINDOW_LUA, List.class);
    @SuppressWarnings("rawtypes")
    private static final DefaultRedisScript<List> FIXED_WINDOW_SCRIPT =
            new DefaultRedisScript<>(FIXED_WINDOW_LUA, List.class);
    private static final DefaultRedisScript<Long> ROLLBACK_FIXED_WINDOW_SCRIPT =
            new DefaultRedisScript<>(ROLLBACK_FIXED_WINDOW_LUA, Long.class);

    private final StringRedisTemplate stringRedisTemplate;

    public RateLimitService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 判断本次请求是否允许通过。
     *
     * @param key    限流 Redis Key，例如 rl:login:ip:127.0.0.1
     * @param limit  时间窗口内最大请求次数
     * @param window 滑动时间窗口
     */
    @SuppressWarnings("unchecked")
    public RateLimitResult check(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        List<Long> result = (List<Long>) stringRedisTemplate.execute(
                SLIDING_WINDOW_SCRIPT,
                List.of(key),
                String.valueOf(now),
                String.valueOf(window.toMillis()),
                String.valueOf(limit),
                now + "-" + UUID.randomUUID()
        );

        // Redis 正常执行时固定返回 [是否允许, 剩余等待秒数]。
        if (result == null || result.size() < 2) {
            throw new IllegalStateException("Redis 限流脚本返回结果异常");
        }
        return new RateLimitResult(result.get(0) == 1L, result.get(1));
    }

    /**
     * 固定窗口限流。Key 通常包含日期，TTL 设置为距离次日零点的秒数。
     */
    @SuppressWarnings("unchecked")
    public RateLimitResult checkFixedWindow(String key, int limit, Duration ttl) {
        List<Long> result = (List<Long>) stringRedisTemplate.execute(
                FIXED_WINDOW_SCRIPT,
                List.of(key),
                String.valueOf(limit),
                String.valueOf(Math.max(1, ttl.toSeconds()))
        );
        if (result == null || result.size() < 2) {
            throw new IllegalStateException("Redis 固定窗口限流脚本返回结果异常");
        }
        return new RateLimitResult(result.get(0) == 1L, result.get(1));
    }

    /** 邮件实际发送失败时归还一次固定窗口额度。 */
    public void rollbackFixedWindow(String key) {
        stringRedisTemplate.execute(ROLLBACK_FIXED_WINDOW_SCRIPT, List.of(key));
    }

    public record RateLimitResult(boolean allowed, long retryAfterSeconds) {
    }
}
