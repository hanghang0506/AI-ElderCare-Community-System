package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;
import java.util.List;

public record QuestionnaireDTO(Long id, String title, String description, String status,
                               LocalDateTime createTime, LocalDateTime updateTime,
                               List<QuestionDTO> questions) {
}
