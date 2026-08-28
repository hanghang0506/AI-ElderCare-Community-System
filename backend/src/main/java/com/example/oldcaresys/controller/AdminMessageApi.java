package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminBatchSendMessageDTO;
import com.example.oldcaresys.entity.DTO.AdminSendMessageDTO;
import com.example.oldcaresys.entity.DTO.BatchNotificationResultDTO;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.service.AdminNotificationService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员单发和批量推送站内消息。 */
@RestController
@RequestMapping("/api/admin/messages")
public class AdminMessageApi {

    private final AdminNotificationService notificationService;

    public AdminMessageApi(AdminNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @OperationLog(value = "管理员单发站内消息", targetIdEl = "#dto.userId", logResult = true)
    @PostMapping("/single")
    public JsonResult<NotificationTaskResultDTO> sendSingle(
            @Valid @RequestBody AdminSendMessageDTO dto) {
        return JsonResult.ok(notificationService.sendSingle(dto, AudienceUtils.get()));
    }

    @OperationLog(value = "管理员批量推送站内消息", logResult = true)
    @PostMapping("/batch")
    public JsonResult<BatchNotificationResultDTO> sendBatch(
            @Valid @RequestBody AdminBatchSendMessageDTO dto) {
        return JsonResult.ok(notificationService.sendBatch(dto, AudienceUtils.get()));
    }
}
