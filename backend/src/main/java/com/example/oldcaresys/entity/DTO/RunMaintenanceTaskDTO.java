package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** 管理员手动执行数据维护任务的请求。 */
@Schema(description = "手动执行定时维护任务")
public record RunMaintenanceTaskDTO(
        @Schema(description = "任务白名单编码",
                allowableValues = {"POINTS_EXPIRATION", "AI_MESSAGE_CLEANUP", "APPOINTMENT_ARCHIVE",
                        "REFRESH_TOKEN_CLEANUP", "APPOINTMENT_REMINDER"},
                example = "REFRESH_TOKEN_CLEANUP")
        @NotBlank(message = "任务编码不能为空") String taskCode) {
}
