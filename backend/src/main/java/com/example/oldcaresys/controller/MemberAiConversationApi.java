package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AiConversationMessageDTO;
import com.example.oldcaresys.entity.DTO.AiSessionCreateDTO;
import com.example.oldcaresys.entity.DTO.AiSessionDTO;
import com.example.oldcaresys.entity.DTO.AiStreamContext;
import com.example.oldcaresys.entity.DTO.AiStreamRequestDTO;
import com.example.oldcaresys.service.AiConversationService;
import com.example.oldcaresys.service.AiConversationStreamService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/member/ai/sessions")
public class MemberAiConversationApi {
    private final AiConversationService conversationService;
    private final AiConversationStreamService streamService;

    public MemberAiConversationApi(AiConversationService conversationService,
                                   AiConversationStreamService streamService) {
        this.conversationService = conversationService;
        this.streamService = streamService;
    }

    @PostMapping
    public JsonResult<AiSessionDTO> create(@Valid @RequestBody AiSessionCreateDTO dto) {
        return JsonResult.ok(conversationService.create(dto, AudienceUtils.get()));
    }

    @GetMapping
    public JsonResult<List<AiSessionDTO>> list() {
        return JsonResult.ok(conversationService.list(AudienceUtils.get()));
    }

    @GetMapping("/{sessionId}")
    public JsonResult<AiSessionDTO> detail(@PathVariable Long sessionId) {
        return JsonResult.ok(conversationService.detail(sessionId, AudienceUtils.get()));
    }

    @GetMapping("/{sessionId}/messages")
    public JsonResult<List<AiConversationMessageDTO>> messages(@PathVariable Long sessionId) {
        return JsonResult.ok(conversationService.messages(sessionId, AudienceUtils.get()));
    }

    @DeleteMapping("/{sessionId}")
    public JsonResult<Boolean> delete(@PathVariable Long sessionId) {
        return JsonResult.ok(conversationService.delete(sessionId, AudienceUtils.get()));
    }

    @PostMapping(value = "/{sessionId}/messages/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<String>>> stream(
            @PathVariable Long sessionId,
            @Valid @RequestBody AiStreamRequestDTO dto) {
        AiStreamContext context = conversationService.prepareStream(
                sessionId, dto, AudienceUtils.get());
        Flux<ServerSentEvent<String>> events = streamService.stream(context)
                // 明确包装成一个个 SSE 事件，避免 MVC 或代理把多个文本块合并后再返回。
                .map(chunk -> ServerSentEvent.builder(chunk).event("message").build());
        return ResponseEntity.ok()
                .header("Cache-Control", "no-cache, no-transform")
                // 部署到 Nginx 后也要求其不要缓冲流式响应。
                .header("X-Accel-Buffering", "no")
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(events);
    }
}
