package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.AiChatRequestDTO;
import com.example.oldcaresys.entity.DTO.AiChatResponseDTO;
import com.example.oldcaresys.entity.User;
import reactor.core.publisher.Flux;

/** 统一 AI 调用入口，后续健康评测和健康指导也通过该服务调用模型。 */
public interface AiService {

    /** 等待模型生成完成后一次性返回完整内容。 */
    AiChatResponseDTO chat(AiChatRequestDTO request, User currentUser);

    /** 使用 SSE 按文本片段返回内容。 */
    Flux<String> streamChat(AiChatRequestDTO request, User currentUser);
}
