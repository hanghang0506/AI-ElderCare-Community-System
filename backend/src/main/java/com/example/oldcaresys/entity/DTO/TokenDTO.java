package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "JWT 双 Token 结果")
public class TokenDTO {
    /** Access Token：2 小时有效，请求时放 Authorization 头 */
    @Schema(description = "业务请求使用的 Access Token，放入 Authorization: Bearer ...")
    private String accessToken;
    /** Refresh Token：7 天有效，用于换取新的 Access Token */
    @Schema(description = "仅用于 /login/v1/refresh 换取新 Token")
    private String refreshToken;
}
