package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "AI SSE 流式消息请求")
public record AiStreamRequestDTO(
        @Schema(description = "会员发送的咨询内容，最长 4000 字", example = "我最近血压偏高，需要注意什么？")
        @NotBlank @Size(max = 4000) String message
) {
}
