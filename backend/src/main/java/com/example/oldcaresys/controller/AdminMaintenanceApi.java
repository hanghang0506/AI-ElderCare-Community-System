package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.MaintenanceTaskResultDTO;
import com.example.oldcaresys.entity.DTO.RunMaintenanceTaskDTO;
import com.example.oldcaresys.service.AdminMaintenanceService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端定时任务手动验收与失败补偿接口。 */
@RestController
@RequestMapping("/api/admin/maintenance/tasks")
public class AdminMaintenanceApi {
    private final AdminMaintenanceService maintenanceService;

    public AdminMaintenanceApi(AdminMaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @OperationLog(value = "手动执行系统维护任务", targetIdEl = "#request.taskCode", logResult = true)
    @PostMapping("/run")
    public JsonResult<MaintenanceTaskResultDTO> run(@Valid @RequestBody RunMaintenanceTaskDTO request) {
        return JsonResult.ok(maintenanceService.run(request, AudienceUtils.get()));
    }
}
