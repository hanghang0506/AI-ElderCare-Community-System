package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 会员提交预约参数，requestId 由客户端为每次点击生成 UUID。 */
@Schema(description = "会员预约体检时段")
public record CreateAppointmentDTO(
        @Schema(description = "预约时段 ID", example = "1") @NotNull Long slotId,
        @Schema(description = "客户端生成的 UUID，重复提交时防止重复扣分",
                example = "appointment-20260822-001")
        @NotBlank @Size(max = 64) String requestId) { }
