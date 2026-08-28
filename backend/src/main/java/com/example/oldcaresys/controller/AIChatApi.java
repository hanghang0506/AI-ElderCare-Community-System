package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AiChatRequestDTO;
import com.example.oldcaresys.entity.DTO.AiChatResponseDTO;
import com.example.oldcaresys.service.AiService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/** AI 基础调用接口：Controller 只负责参数接收，模型调用统一交给 AiService。 */
@RestController
@RequestMapping("/api/member/ai")
public class AIChatApi {

    private final AiService aiService;

    public AIChatApi(AiService aiService) {
        this.aiService = aiService;
    }

    /** 普通调用：模型回答完成后通过统一 JsonResult 一次性返回。 */
    @PostMapping(value = "/chat", produces = MediaType.APPLICATION_JSON_VALUE)
    public JsonResult<AiChatResponseDTO> chat(@Valid @RequestBody AiChatRequestDTO request) {
        return JsonResult.ok(aiService.chat(request, AudienceUtils.get()));
    }

    /** 流式调用：保持 SSE 连接，并按模型生成顺序逐段返回文本。 */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<String>>> streamChat(
            @Valid @RequestBody AiChatRequestDTO request) {
        Flux<ServerSentEvent<String>> events = aiService.streamChat(request, AudienceUtils.get())
                .map(chunk -> ServerSentEvent.builder(chunk).event("message").build());
        return ResponseEntity.ok()
                .header("Cache-Control", "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(events);
    }
}
