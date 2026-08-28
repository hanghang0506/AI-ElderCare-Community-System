package com.example.oldcaresys.entity.DTO;

/** 批量推送受理统计。 */
public record BatchNotificationResultDTO(
        int targetCount,
        int acceptedCount,
        int duplicateCount,
        int failedCount) {
}
