package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 受控文件访问结果；URL 到期后必须重新向后端申请。 */
@Schema(description = "OSS 受控访问地址")
public record FileAccessDTO(
        @Schema(description = "短期签名 URL") String url,
        @Schema(description = "URL 过期时间") LocalDateTime expireTime,
        @Schema(description = "原始文件名") String originalName) {
}
