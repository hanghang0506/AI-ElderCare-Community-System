package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.AiStreamContext;
import com.example.oldcaresys.mapper.AiConversationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiConversationStreamServiceTest {
    @Mock private AiGenerationService aiGenerationService;
    @Mock private AiConversationMapper mapper;
    private AiConversationStreamService service;
    private AiStreamContext context;

    @BeforeEach
    void setUp() {
        service = new AiConversationStreamService(aiGenerationService, mapper);
        context = new AiStreamContext(7L, 8L, 9L, "你好", List.of());
    }

    @Test
    void successPersistsCompleteAssistantContent() {
        when(aiGenerationService.streamConversation(List.of(), "你好"))
                .thenReturn(Flux.just("第一段", "第二段"));

        assertEquals(List.of("第一段", "第二段"),
                service.stream(context).collectList().block());

        verify(mapper).finishAssistantMessage(eq(9L), eq(7L), eq("第一段第二段"),
                eq("SUCCESS"), isNull(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void providerFailurePersistsFailedMessageAndReturnsSafeText() {
        when(aiGenerationService.streamConversation(List.of(), "你好"))
                .thenReturn(Flux.error(new IllegalStateException("private provider response")));

        assertEquals(List.of("[AI 服务暂时不可用，请稍后重试]"),
                service.stream(context).collectList().block());

        verify(mapper).finishAssistantMessage(9L, 7L, "", "FAILED",
                "IllegalStateException", null);
    }

}
