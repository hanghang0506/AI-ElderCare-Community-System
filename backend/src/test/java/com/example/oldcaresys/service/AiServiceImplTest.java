package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.DTO.AiChatRequestDTO;
import com.example.oldcaresys.entity.DTO.AiChatResponseDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.serviceImpl.AiServiceImpl;
import com.example.oldcaresys.util.SensitiveDataSanitizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** AI 基础服务单元测试，不调用真实 DeepSeek，避免测试产生费用。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiServiceImplTest {

    @Mock
    private ChatClient chatClient;
    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;
    @Mock
    private ChatClient.CallResponseSpec callResponseSpec;
    @Mock
    private ChatClient.StreamResponseSpec streamResponseSpec;
    @Mock
    private ChatClient.AdvisorSpec advisorSpec;
    @Mock
    private SysConfigService sysConfigService;

    private AiServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AiServiceImpl(chatClient, sysConfigService, new SensitiveDataSanitizer());
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.advisors(anyConsumer())).thenAnswer(invocation -> {
            Consumer<ChatClient.AdvisorSpec> consumer = invocation.getArgument(0);
            consumer.accept(advisorSpec);
            return requestSpec;
        });
        when(advisorSpec.param(anyString(), any())).thenReturn(advisorSpec);
    }

    @Test
    void normalChatUsesDynamicPromptAndUserScopedConversationId() {
        when(sysConfigService.getString(SysConfigKey.AI_CHAT_SYSTEM_PROMPT))
                .thenReturn("你是养老社区健康助手");
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("保持适量运动");

        AiChatResponseDTO response = service.chat(
                new AiChatRequestDTO("给出一条健康建议", "web-001"), user(7L));

        assertEquals("保持适量运动", response.content());
        verify(requestSpec).system("你是养老社区健康助手");
        verify(advisorSpec).param(ChatMemory.CONVERSATION_ID, "7:web-001");
    }

    @Test
    void streamChatReturnsChunksInOrder() {
        when(sysConfigService.getString(SysConfigKey.AI_CHAT_SYSTEM_PROMPT))
                .thenReturn("你是养老社区健康助手");
        when(requestSpec.stream()).thenReturn(streamResponseSpec);
        when(streamResponseSpec.content()).thenReturn(Flux.just("第一段", "第二段"));

        List<String> chunks = service.streamChat(
                        new AiChatRequestDTO("生成建议", "web-002"), user(8L))
                .collectList()
                .block();

        assertEquals(List.of("第一段", "第二段"), chunks);
        verify(advisorSpec).param(ChatMemory.CONVERSATION_ID, "8:web-002");
    }

    @Test
    void streamErrorIsConvertedToSafeMessage() {
        when(sysConfigService.getString(SysConfigKey.AI_CHAT_SYSTEM_PROMPT))
                .thenThrow(new IllegalStateException("provider unavailable"));

        List<String> chunks = service.streamChat(
                        new AiChatRequestDTO("生成建议", "web-003"), user(9L))
                .collectList()
                .block();

        assertEquals(List.of("[AI 服务暂时不可用，请稍后重试]"), chunks);
    }

    @Test
    void unauthenticatedUserIsRejectedBeforeCallingModel() {
        BizException exception = assertThrows(BizException.class,
                () -> service.chat(new AiChatRequestDTO("你好", "web-004"), null));

        assertEquals(401, exception.getCode());
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole("MEMBER");
        return user;
    }

    @SuppressWarnings("unchecked")
    private Consumer<ChatClient.AdvisorSpec> anyConsumer() {
        return any(Consumer.class);
    }
}
