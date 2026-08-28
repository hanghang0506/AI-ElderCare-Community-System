package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "邮箱验证码重置密码请求")
public class ResetPasswordDTO {
    @Schema(description = "已与账号绑定的邮箱", example = "member@example.com")
    private String email;
    @Schema(description = "6 位邮箱验证码", example = "123456")
    private String code;
    @Schema(description = "新密码", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String newPassword;
}
