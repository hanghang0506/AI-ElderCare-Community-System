package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 管理员显式设置会员新密码，避免所有会员共用固定初始密码。 */
public record AdminResetPasswordDTO(
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 32, message = "密码长度必须为6到32位")
        String newPassword) {
}
