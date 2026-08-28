package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Refresh Token 轮换或登出请求")
public class RefreshDTO {
    @Schema(description = "登录/刷新后返回的 Refresh Token，不能用于普通业务接口",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;
}
