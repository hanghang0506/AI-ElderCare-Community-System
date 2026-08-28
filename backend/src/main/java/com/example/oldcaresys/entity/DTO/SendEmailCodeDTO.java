package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "找回密码邮箱验证码发送请求")
public class SendEmailCodeDTO {
    /** 注册手机号，用于确认找回密码的账号 */
    @Schema(description = "已注册手机号", example = "13800138000")
    private String phone;
    /** 该手机号账号已绑定的邮箱 */
    @Schema(description = "该手机号已绑定的邮箱", example = "member@example.com")
    private String email;
}
