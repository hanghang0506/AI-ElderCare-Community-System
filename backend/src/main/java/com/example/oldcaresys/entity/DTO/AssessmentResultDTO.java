package com.example.oldcaresys.entity.DTO;

import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record AssessmentResultDTO(Long id, Long questionnaireId, JsonNode answers,
                                  Integer aiScore, String aiSuggestion, String status,
                                  String lastError, LocalDateTime completedTime,
                                  LocalDateTime createTime) {
}
