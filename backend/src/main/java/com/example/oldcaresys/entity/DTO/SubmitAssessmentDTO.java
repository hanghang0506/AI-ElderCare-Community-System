package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "健康评测提交请求")
public record SubmitAssessmentDTO(
        @Schema(description = "已发布的问卷 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull Long questionnaireId,
        @Schema(description = "客户端生成的幂等请求号，重复提交不重复发放积分", example = "assessment-20260822-001",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = 64) String requestId,
        @Schema(description = "答案列表", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty List<@Valid AssessmentAnswerDTO> answers
) {
}
