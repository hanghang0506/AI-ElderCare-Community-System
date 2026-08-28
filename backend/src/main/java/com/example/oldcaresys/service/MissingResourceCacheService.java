package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.CacheName;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

/**
 * 不存在资源的短期负缓存。
 *
 * <p>详情查询抛出 404 时，{@code @Cacheable} 不会保存异常结果，因此反复请求不存在的 ID
 * 仍会持续访问数据库。这里仅保存 Boolean 标记，TTL 由 RedisConfig 统一设置为 5 分钟；
 * 管理员新增、修改或启用资源后会清除标记，避免误伤刚生效的数据。</p>
 */
@Service
public class MissingResourceCacheService {

    private final Cache activityMissingCache;
    private final Cache packageMissingCache;

    public MissingResourceCacheService(CacheManager cacheManager) {
        this.activityMissingCache = requiredCache(cacheManager, CacheName.ACTIVITY_MISSING);
        this.packageMissingCache = requiredCache(cacheManager, CacheName.APPOINTMENT_PACKAGE_MISSING);
    }

    public boolean isActivityMissing(Long activityId) {
        return Boolean.TRUE.equals(activityMissingCache.get(activityId, Boolean.class));
    }

    public void markActivityMissing(Long activityId) {
        activityMissingCache.put(activityId, Boolean.TRUE);
    }

    public void clearActivityMissing(Long activityId) {
        activityMissingCache.evict(activityId);
    }

    public boolean isPackageMissing(Long packageId) {
        return Boolean.TRUE.equals(packageMissingCache.get(packageId, Boolean.class));
    }

    public void markPackageMissing(Long packageId) {
        packageMissingCache.put(packageId, Boolean.TRUE);
    }

    public void clearPackageMissing(Long packageId) {
        packageMissingCache.evict(packageId);
    }

    private Cache requiredCache(CacheManager cacheManager, String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            throw new IllegalStateException("未配置缓存：" + cacheName);
        }
        return cache;
    }
}
