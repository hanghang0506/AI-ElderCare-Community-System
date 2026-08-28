package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.SysConfig;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.SysConfigService;
import com.example.oldcaresys.util.AudienceUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SysConfigApiTest {

    @Mock
    private SysConfigService sysConfigService;
    @InjectMocks
    private SysConfigApi sysConfigApi;

    @AfterEach
    void clearCurrentUser() {
        AudienceUtils.remove();
    }

    @Test
    void memberCannotReadConfigList() {
        saveCurrentUser("MEMBER");

        BizException exception = assertThrows(BizException.class, sysConfigApi::list);

        assertEquals(403, exception.getCode());
        verifyNoInteractions(sysConfigService);
    }

    @Test
    void memberCannotUpdateConfig() {
        saveCurrentUser("MEMBER");

        BizException exception = assertThrows(BizException.class,
                () -> sysConfigApi.update(config("register_bonus_points", "120")));

        assertEquals(403, exception.getCode());
        verifyNoInteractions(sysConfigService);
    }

    @Test
    void adminCanReadConfigByKey() {
        saveCurrentUser("ADMIN");
        SysConfig config = config("register_bonus_points", "100");
        when(sysConfigService.getByKey("register_bonus_points")).thenReturn(config);

        JsonResult<SysConfig> result = sysConfigApi.getByKey("register_bonus_points");

        assertEquals(200, result.getCode());
        assertEquals(config, result.getData());
    }

    @Test
    void adminCanUpdateConfig() {
        saveCurrentUser("ADMIN");
        SysConfig config = config("register_bonus_points", "120");
        when(sysConfigService.update(config)).thenReturn(true);

        JsonResult<Boolean> result = sysConfigApi.update(config);

        assertEquals(200, result.getCode());
        assertTrue(result.getData());
        verify(sysConfigService).update(config);
    }

    private void saveCurrentUser(String role) {
        User user = new User();
        user.setId(1L);
        user.setRole(role);
        AudienceUtils.save(user);
    }

    private SysConfig config(String key, String value) {
        SysConfig config = new SysConfig();
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }
}
