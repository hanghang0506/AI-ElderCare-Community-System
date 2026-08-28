package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

/** 仅用于 OpenAPI 展示的注册请求模型。 */
@Schema(description = "会员注册请求")
public record RegisterRequestDocDTO(
        @Schema(description = "手机号", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
        String phone,
        @Schema(description = "邮箱，用于找回密码", example = "member@example.com")
        String email,
        @Schema(description = "登录密码", accessMode = Schema.AccessMode.WRITE_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED)
        String password,
        @Schema(description = "获取图形验证码时传入的 id，调试期可为 null", example = "register-test")
        String captchaId,
        @Schema(description = "图形验证码", example = "a3k9", requiredMode = Schema.RequiredMode.REQUIRED)
        String captcha) {
}
