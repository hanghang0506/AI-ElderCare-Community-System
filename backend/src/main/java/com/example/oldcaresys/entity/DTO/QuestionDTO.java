package com.example.oldcaresys.entity.DTO;

import java.util.List;

public record QuestionDTO(Long id, Long questionnaireId, String content,
                          String type, List<String> options, Integer sortOrder) {
}
