package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

public record QuestionnaireStatusDTO(@NotBlank String status) {
}
