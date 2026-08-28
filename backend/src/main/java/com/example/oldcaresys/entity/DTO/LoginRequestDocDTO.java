package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 仅用于 OpenAPI 展示的登录请求模型。
 * 运行时仍沿用现有 Login 参数，避免改动已调通的登录业务。
 */
@Schema(description = "账号登录请求")
public record LoginRequestDocDTO(
        @Schema(description = "手机号", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
        String phone,
        @Schema(description = "登录密码", accessMode = Schema.AccessMode.WRITE_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED)
        String password,
        @Schema(description = "获取图形验证码时传入的 id，调试期可为 null", example = "login-test")
        String captchaId,
        @Schema(description = "图形验证码", example = "a3k9", requiredMode = Schema.RequiredMode.REQUIRED)
        String captcha) {
}
