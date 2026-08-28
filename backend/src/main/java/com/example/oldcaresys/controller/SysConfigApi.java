package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.SysConfig;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.SysConfigService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/config")
public class SysConfigApi {

    private final SysConfigService sysConfigService;

    @Autowired
    public SysConfigApi(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @GetMapping
    public JsonResult<List<SysConfig>> list() {
        requireAdmin();
        return JsonResult.ok(sysConfigService.list());
    }

    @GetMapping("{configKey}")
    public JsonResult<SysConfig> getByKey(@PathVariable String configKey) {
        requireAdmin();
        SysConfig config = sysConfigService.getByKey(configKey);
        if (config == null) {
            throw new BizException("配置不存在", 404);
        }
        return JsonResult.ok(config);
    }

    @OperationLog(value = "更新系统配置", targetIdEl = "#config.configKey", logResult = true)
    @PostMapping("update")
    public JsonResult<Boolean> update(@RequestBody SysConfig config) {
        requireAdmin();
        boolean ok = sysConfigService.update(config);
        if (!ok) {
            throw new BizException("更新失败，请检查配置键和值");
        }
        return JsonResult.ok(true);
    }

    /** 项目未引入 Spring Security，管理端接口统一使用当前 JWT 用户角色校验。 */
    private void requireAdmin() {
        User current = AudienceUtils.get();
        if (current == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("无权限访问管理端配置", 403);
        }
    }
}
