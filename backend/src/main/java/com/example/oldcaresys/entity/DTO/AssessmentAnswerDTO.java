package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

@Schema(description = "单道评测题答案")
public record AssessmentAnswerDTO(
        @Schema(description = "题目 ID", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull Long questionId,
        @Schema(description = "答案 JSON：单选为字符串，多选为数组，文本题为字符串", example = "\"A\"",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull JsonNode answer) {
}
