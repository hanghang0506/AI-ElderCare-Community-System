package com.example.oldcaresys.entity.DTO;

import java.util.List;

/** 建立 SSE 前已经持久化的消息和最近十轮上下文。 */
public record AiStreamContext(Long userId, Long sessionId, Long assistantMessageId,
                              String userMessage, List<AiContextMessageDTO> history) {
}
