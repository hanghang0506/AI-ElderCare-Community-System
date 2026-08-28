package com.example.oldcaresys.service;

import com.example.oldcaresys.common.RateLimitException;
import com.example.oldcaresys.common.constant.RedisKey;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 登录密码失败计数与手机号锁定服务。
 * 连续输错 5 次后锁定 30 分钟；登录成功会清除历史失败次数。
 */
@Service
public class LoginAttemptService {

    private static final int MAX_FAILURES = 5;

    private static final String RECORD_FAILURE_LUA = """
            local failKey = KEYS[1]
            local lockKey = KEYS[2]
            local maxFailures = tonumber(ARGV[1])
            local failureTtl = tonumber(ARGV[2])
            local lockTtl = tonumber(ARGV[3])

            local count = redis.call('INCR', failKey)
            if count == 1 then
                redis.call('EXPIRE', failKey, failureTtl)
            end

            if count >= maxFailures then
                redis.call('SET', lockKey, '1', 'EX', lockTtl)
                redis.call('DEL', failKey)
                return {count, lockTtl}
            end

            return {count, 0}
            """;

    @SuppressWarnings("rawtypes")
    private static final DefaultRedisScript<List> RECORD_FAILURE_SCRIPT =
            new DefaultRedisScript<>(RECORD_FAILURE_LUA, List.class);

    private final StringRedisTemplate stringRedisTemplate;

    public LoginAttemptService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /** 登录开始前检查手机号是否仍在锁定期。 */
    public void checkLocked(String phone) {
        Long ttl = stringRedisTemplate.getExpire(RedisKey.loginLock(phone), TimeUnit.SECONDS);
        if (ttl != null && ttl > 0) {
            throw new RateLimitException("密码错误次数过多，请稍后再试", ttl);
        }
    }

    /**
     * 记录一次密码错误。
     * 第 5 次错误会立即创建 30 分钟锁定 Key，并通过 429 告知客户端。
     */
    @SuppressWarnings("unchecked")
    public void recordFailure(String phone) {
        List<Long> result = (List<Long>) stringRedisTemplate.execute(
                RECORD_FAILURE_SCRIPT,
                List.of(RedisKey.loginFailure(phone), RedisKey.loginLock(phone)),
                String.valueOf(MAX_FAILURES),
                String.valueOf(RedisKey.LOGIN_FAILURE_TTL_SECONDS),
                String.valueOf(RedisKey.LOGIN_LOCK_TTL_SECONDS)
        );

        if (result == null || result.size() < 2) {
            throw new IllegalStateException("Redis 登录失败计数脚本返回结果异常");
        }
        long retryAfter = result.get(1);
        if (retryAfter > 0) {
            throw new RateLimitException("密码连续错误 5 次，账号已锁定 30 分钟", retryAfter);
        }
    }

    /** 登录成功后清除失败次数和可能残留的锁定状态。 */
    public void clearFailures(String phone) {
        stringRedisTemplate.delete(List.of(
                RedisKey.loginFailure(phone),
                RedisKey.loginLock(phone)
        ));
    }
}
