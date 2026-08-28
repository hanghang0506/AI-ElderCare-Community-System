package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminQuestionnaireSaveDTO(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 1000) String description
) {
}
