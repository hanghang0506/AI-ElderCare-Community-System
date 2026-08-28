package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import com.example.oldcaresys.service.AdminDashboardService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端仪表盘统计接口。 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardApi {

    private final AdminDashboardService dashboardService;

    public AdminDashboardApi(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public JsonResult<AdminDashboardDTO> summary() {
        return JsonResult.ok(dashboardService.summary(AudienceUtils.get()));
    }
}
