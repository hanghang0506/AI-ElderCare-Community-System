package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "创建 AI 健康咨询会话")
public record AiSessionCreateDTO(
        @Schema(description = "会话名称", example = "血压健康咨询")
        @NotBlank @Size(max = 100) String sessionName) {
}
