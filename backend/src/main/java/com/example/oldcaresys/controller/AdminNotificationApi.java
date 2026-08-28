package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.NotificationTaskDTO;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.service.AdminNotificationService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端通知任务、失败记录和手动补偿入口。 */
@RestController
@RequestMapping("/api/admin/notifications")
public class AdminNotificationApi {

    private final AdminNotificationService notificationService;

    public AdminNotificationApi(AdminNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/tasks")
    public JsonResult<PageInfo<NotificationTaskDTO>> tasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return JsonResult.ok(notificationService.tasks(
                status, userId, pageNum, pageSize, AudienceUtils.get()));
    }

    @GetMapping("/failures")
    public JsonResult<PageInfo<NotificationTaskDTO>> failures(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return JsonResult.ok(notificationService.failures(
                userId, pageNum, pageSize, AudienceUtils.get()));
    }

    @OperationLog(value = "补偿重试站内通知", targetIdEl = "#taskId", logResult = true)
    @PostMapping("/{taskId}/retry")
    public JsonResult<NotificationTaskResultDTO> retry(@PathVariable Long taskId) {
        return JsonResult.ok(notificationService.retry(taskId, AudienceUtils.get()));
    }
}
