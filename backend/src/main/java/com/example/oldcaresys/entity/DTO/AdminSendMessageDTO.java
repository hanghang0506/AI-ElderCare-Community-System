package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 管理员单发站内消息。 */
@Schema(description = "管理员向单个会员发送站内消息")
public record AdminSendMessageDTO(
        @Schema(description = "接收会员 ID", example = "2")
        @NotNull(message = "接收会员ID不能为空") Long userId,
        @Schema(description = "消息类型", allowableValues = {"APPOINTMENT", "ACTIVITY", "SYSTEM", "HEALTH_REMINDER"})
        @NotBlank(message = "消息类型不能为空") String type,
        @Schema(description = "消息标题", example = "系统通知")
        @NotBlank(message = "消息标题不能为空")
        @Size(max = 200, message = "消息标题不能超过200字") String title,
        @Schema(description = "消息正文")
        @NotBlank(message = "消息内容不能为空")
        @Size(max = 5000, message = "消息内容不能超过5000字") String content,
        @Schema(description = "幂等请求 ID", example = "message-20260822-001")
        @NotBlank(message = "请求幂等ID不能为空")
        @Size(min = 8, max = 80, message = "请求幂等ID长度必须为8到80位") String requestId) {
}
