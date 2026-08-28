package com.example.oldcaresys.entity.DTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record HealthGuidanceDTO(Long id, Long healthRecordId, String indicator,
                                LocalDate abnormalDate, String type, String content,
                                String status, Integer isRead, LocalDateTime createTime) {
}
