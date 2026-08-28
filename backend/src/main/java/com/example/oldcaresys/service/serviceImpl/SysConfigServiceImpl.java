package com.example.oldcaresys.service.serviceImpl;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.SysConfig;
import com.example.oldcaresys.mapper.SysConfigMapper;
import com.example.oldcaresys.service.SysConfigService;
import com.example.oldcaresys.service.SysConfigCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysConfigServiceImpl implements SysConfigService {

    @Autowired
    private SysConfigMapper sysConfigMapper;

    @Autowired
    private SysConfigCacheService sysConfigCacheService;

    @Override
    public List<SysConfig> list() {
        return sysConfigCacheService.list();
    }

    @Override
    public SysConfig getByKey(String configKey) {
        validateSupportedKey(configKey);
        return sysConfigCacheService.getByKey(configKey);
    }

    @Override
    public String getString(String configKey) {
        SysConfig config = getRequiredConfig(configKey);
        if (config.getConfigValue() == null) {
            throw new BizException("系统配置值为空：" + configKey, 500);
        }
        return config.getConfigValue();
    }

    @Override
    public int getInt(String configKey) {
        try {
            return Integer.parseInt(getString(configKey).trim());
        } catch (NumberFormatException e) {
            throw new BizException("系统配置不是有效整数：" + configKey, 500);
        }
    }

    @Override
    public long getLong(String configKey) {
        try {
            return Long.parseLong(getString(configKey).trim());
        } catch (NumberFormatException e) {
            throw new BizException("系统配置不是有效整数：" + configKey, 500);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.SYS_CONFIG, key = "#config.configKey"),
            // 列表缓存目前只有固定 key，精确删除比 allEntries 扫描更可控。
            @CacheEvict(cacheNames = CacheName.SYS_CONFIG_LIST, key = "'all'")
    })
    public boolean update(SysConfig config) {
        if (config == null
                || config.getConfigKey() == null
                || config.getConfigKey().isBlank()
                || config.getConfigValue() == null) {
            throw new BizException("配置键和值不能为空", 400);
        }

        validateSupportedKey(config.getConfigKey());

        if (sysConfigMapper.selectByKey(config.getConfigKey()) == null) {
            throw new BizException("配置不存在", 404);
        }

        validateValue(config.getConfigKey(), config.getConfigValue());
        // 数据库更新成功后，@CacheEvict 删除单项和列表缓存；下次查询重新回填。
        return sysConfigMapper.update(config) > 0;
    }

    /** 获取必需配置；数据库缺少基础配置属于服务端配置错误。 */
    private SysConfig getRequiredConfig(String configKey) {
        SysConfig config = getByKey(configKey);
        if (config == null) {
            throw new BizException("系统配置不存在：" + configKey, 500);
        }
        return config;
    }

    /** 未知配置键不进入 Redis 和数据库，避免随机 key 持续穿透缓存。 */
    private void validateSupportedKey(String configKey) {
        if (!SysConfigKey.isSupported(configKey)) {
            throw new BizException("不支持的配置键", 404);
        }
    }

    /** 按已知配置的业务含义校验值，防止错误配置导致后续业务运行失败。 */
    private void validateValue(String configKey, String configValue) {
        switch (configKey) {
            case SysConfigKey.AI_CHAT_SYSTEM_PROMPT -> {
                if (configValue.isBlank()) {
                    throw new BizException("AI 系统提示词不能为空", 400);
                }
            }
            case SysConfigKey.REGISTER_BONUS_POINTS,
                 SysConfigKey.CHECKIN_BONUS_POINTS,
                 SysConfigKey.ASSESSMENT_BONUS_POINTS -> requireIntegerAtLeast(configValue, 0, "积分配置");
            case SysConfigKey.POINTS_VALIDITY_DAYS -> requireIntegerAtLeast(configValue, 1, "积分有效期");
            case SysConfigKey.HEALTH_ASSESSMENT_MIN_SCORE -> {
                int score = parseInteger(configValue, "健康评估最低分");
                if (score < 0 || score > 100) {
                    throw new BizException("健康评估最低分必须在 0 到 100 之间", 400);
                }
            }
            case SysConfigKey.ACCESS_TOKEN_EXPIRE_HOURS ->
                    requireIntegerAtLeast(configValue, 1, "Access Token 有效期");
            case SysConfigKey.REFRESH_TOKEN_EXPIRE_DAYS ->
                    requireIntegerAtLeast(configValue, 1, "Refresh Token 有效期");
            default -> {
                // 允许后续扩展新的字符串配置，具体业务接入时再增加专属校验规则。
            }
        }
    }

    private void requireIntegerAtLeast(String value, int minimum, String name) {
        int number = parseInteger(value, name);
        if (number < minimum) {
            throw new BizException(name + "不能小于 " + minimum, 400);
        }
    }

    private int parseInteger(String value, String name) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new BizException(name + "必须是整数", 400);
        }
    }
}
