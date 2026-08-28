package com.example.oldcaresys.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Redis 常用操作封装。
 * 业务代码统一通过这里操作 Redis，不直接使用 RedisTemplate。
 */
@Component
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public RedisUtil(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /** 写入，无过期时间 */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /** 写入并设置过期时间（秒） */
    public void set(String key, Object value, long seconds) {
        redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(seconds));
    }

    /** 读取 */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /** 读取并转成指定类型 */
    public <T> T get(String key, Class<T> clazz) {
        Object value = get(key);
        return value == null ? null : clazz.cast(value);
    }

    /** 读取字符串值 */
    public String getString(String key) {
        Object value = get(key);
        return value == null ? null : value.toString();
    }

    /** 删除，返回是否删除成功 */
    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    /** 批量删除，返回删除数量 */
    public long delete(Collection<String> keys) {
        Long deleted = redisTemplate.delete(keys);
        return deleted == null ? 0 : deleted;
    }

    /** 判断 key 是否存在 */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /** 设置过期时间（秒） */
    public boolean expire(String key, long seconds) {
        return Boolean.TRUE.equals(redisTemplate.expire(key, Duration.ofSeconds(seconds)));
    }

    /** 查询剩余过期时间（秒），-1 表示永久，-2 表示不存在 */
    public long getExpire(String key) {
        Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return expire == null ? -2 : expire;
    }

    /** 自增 1，返回自增后的值 */
    public long increment(String key) {
        Long value = redisTemplate.opsForValue().increment(key);
        return value == null ? 0 : value;
    }

    /** 自增指定步长 */
    public long increment(String key, long delta) {
        Long value = redisTemplate.opsForValue().increment(key, delta);
        return value == null ? 0 : value;
    }

    /** 自减 1 */
    public long decrement(String key) {
        Long value = redisTemplate.opsForValue().decrement(key);
        return value == null ? 0 : value;
    }

    /** 仅当 key 不存在时写入，返回是否写入成功（可用于防重复/简单锁） */
    public boolean setIfAbsent(String key, Object value, long seconds) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, Duration.ofSeconds(seconds)));
    }

    /** Hash 写入 */
    public void hSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    /** Hash 读取 */
    public Object hGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    /** 获取整个 Hash */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }
}
