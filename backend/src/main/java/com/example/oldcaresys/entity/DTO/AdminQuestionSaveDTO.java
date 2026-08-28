package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminQuestionSaveDTO(
        @NotBlank @Size(max = 500) String content,
        @NotBlank String type,
        List<@NotBlank @Size(max = 200) String> options,
        @NotNull @PositiveOrZero Integer sortOrder
) {
}
