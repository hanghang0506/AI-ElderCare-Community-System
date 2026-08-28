package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.SysConfig;
import com.example.oldcaresys.mapper.SysConfigMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 系统配置缓存查询层。
 * 单独拆成 Spring Bean，避免同一个类内部调用绕过 @Cacheable 代理。
 */
@Service
public class SysConfigCacheService {

    private final SysConfigMapper sysConfigMapper;

    public SysConfigCacheService(SysConfigMapper sysConfigMapper) {
        this.sysConfigMapper = sysConfigMapper;
    }

    /**
     * 按 key 查询配置：未命中时查询数据库并回填；sync 减少热点 key 失效时的并发回源。
     */
    @Cacheable(cacheNames = CacheName.SYS_CONFIG, key = "#configKey", sync = true)
    public SysConfig getByKey(String configKey) {
        SysConfig config = sysConfigMapper.selectByKey(configKey);
        if (config == null) {
            // 异常结果不会写入缓存，数据库缺失的合法配置明确返回 404。
            throw new BizException("配置不存在", 404);
        }
        return config;
    }

    /** 缓存配置列表；更新任意配置后会整体失效。 */
    @Cacheable(cacheNames = CacheName.SYS_CONFIG_LIST, key = "'all'", sync = true)
    public List<SysConfig> list() {
        return sysConfigMapper.selectList();
    }
}
