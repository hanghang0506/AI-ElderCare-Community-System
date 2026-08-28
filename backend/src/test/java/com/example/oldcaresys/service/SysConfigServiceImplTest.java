package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.SysConfig;
import com.example.oldcaresys.mapper.SysConfigMapper;
import com.example.oldcaresys.service.serviceImpl.SysConfigServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SysConfigServiceImplTest {

    @Mock
    private SysConfigMapper sysConfigMapper;
    @Mock
    private SysConfigCacheService sysConfigCacheService;
    @InjectMocks
    private SysConfigServiceImpl sysConfigService;

    @Test
    void readsIntegerThroughUnifiedService() {
        when(sysConfigCacheService.getByKey(SysConfigKey.REGISTER_BONUS_POINTS))
                .thenReturn(config(SysConfigKey.REGISTER_BONUS_POINTS, "120"));

        assertEquals(120, sysConfigService.getInt(SysConfigKey.REGISTER_BONUS_POINTS));
    }

    @Test
    void rejectsUnknownConfigBeforeUpdate() {
        SysConfig config = config("unknown_key", "value");

        BizException exception = assertThrows(BizException.class,
                () -> sysConfigService.update(config));

        assertEquals(404, exception.getCode());
        assertEquals("不支持的配置键", exception.getMessage());
    }

    @Test
    void rejectsInvalidTokenDuration() {
        SysConfig config = config(SysConfigKey.ACCESS_TOKEN_EXPIRE_HOURS, "0");
        when(sysConfigMapper.selectByKey(config.getConfigKey())).thenReturn(config);

        BizException exception = assertThrows(BizException.class,
                () -> sysConfigService.update(config));

        assertEquals(400, exception.getCode());
    }

    @Test
    void updatesValidConfig() {
        SysConfig config = config(SysConfigKey.REGISTER_BONUS_POINTS, "120");
        when(sysConfigMapper.selectByKey(config.getConfigKey())).thenReturn(config);
        when(sysConfigMapper.update(config)).thenReturn(1);

        assertTrue(sysConfigService.update(config));
        verify(sysConfigMapper).update(config);
    }

    private SysConfig config(String key, String value) {
        SysConfig config = new SysConfig();
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }
}
