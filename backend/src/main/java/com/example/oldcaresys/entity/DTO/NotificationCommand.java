package com.example.oldcaresys.entity.DTO;

/** 业务模块提交给统一通知服务的内部命令。 */
public record NotificationCommand(
        Long userId,
        String type,
        String title,
        String content,
        String bizType,
        Long bizId,
        String idempotencyKey) {
}
