package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 管理员手动调整积分；正数增加，负数扣减。 */
@Schema(description = "管理员人工调整会员积分")
public record AdminAdjustPointsDTO(
        @Schema(description = "正数增加，负数扣减", example = "100")
        @NotNull(message = "积分变动数量不能为空") Integer changeAmount,
        @Schema(description = "审计用业务原因", example = "社区志愿服务奖励")
        @NotBlank(message = "积分调整原因不能为空")
        @Size(max = 255, message = "积分调整原因不能超过255字") String reason,
        @Schema(description = "客户端幂等 ID，重复提交不会重复调整", example = "points-20260822-001")
        @NotBlank(message = "请求幂等ID不能为空")
        @Size(min = 8, max = 80, message = "请求幂等ID长度必须为8到80位") String requestId) {
}
