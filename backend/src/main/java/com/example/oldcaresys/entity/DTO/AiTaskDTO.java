package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

public record AiTaskDTO(Long id, Long userId, String bizType, Long bizId,
                        String status, Integer retryCount, LocalDateTime nextRetryTime,
                        String lastError, LocalDateTime createTime, LocalDateTime updateTime) {
}
