package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 管理员启用或禁用会员。 */
public record UpdateMemberStatusDTO(
        @NotBlank(message = "会员状态不能为空") String status) {
}
