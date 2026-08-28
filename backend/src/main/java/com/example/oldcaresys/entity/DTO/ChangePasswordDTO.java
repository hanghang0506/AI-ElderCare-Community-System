package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 用户修改本人密码。 */
public record ChangePasswordDTO(
        @NotBlank(message = "原密码不能为空") String oldPassword,
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 32, message = "新密码长度必须为6到32位") String newPassword,
        @NotBlank(message = "确认密码不能为空") String confirmPassword) {
}
