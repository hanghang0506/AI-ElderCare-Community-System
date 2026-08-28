package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

public record AiConversationMessageDTO(Long id, Long sessionId, String role,
                                       String message, String status, String errorMessage,
                                       Long firstTokenMs, LocalDateTime createTime) {
}
