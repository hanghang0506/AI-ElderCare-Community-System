package com.example.oldcaresys.service.serviceImpl;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.DTO.AiChatRequestDTO;
import com.example.oldcaresys.entity.DTO.AiChatResponseDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.AiService;
import com.example.oldcaresys.service.SysConfigService;
import com.example.oldcaresys.util.SensitiveDataSanitizer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.concurrent.TimeUnit;

/**
 * DeepSeek 调用实现。
 *
 * <p>日志只记录用户编号、调用类型、耗时和异常类型，不记录 API Key、系统提示词、
 * 用户原始消息或模型完整回答，避免健康数据等敏感信息进入日志。</p>
 */
@Slf4j
@Service
public class AiServiceImpl implements AiService {

    private static final String STREAM_ERROR_MESSAGE = "[AI 服务暂时不可用，请稍后重试]";

    private final ChatClient aiChatClient;
    private final SysConfigService sysConfigService;
    private final SensitiveDataSanitizer sanitizer;

    public AiServiceImpl(@Qualifier("aiChatClient") ChatClient aiChatClient,
                         SysConfigService sysConfigService,
                         SensitiveDataSanitizer sanitizer) {
        this.aiChatClient = aiChatClient;
        this.sysConfigService = sysConfigService;
        this.sanitizer = sanitizer;
    }

    @Override
    public AiChatResponseDTO chat(AiChatRequestDTO request, User currentUser) {
        Long userId = requireAuthenticatedUser(currentUser);
        String memoryConversationId = buildMemoryConversationId(userId, request.conversationId());
        long startNanos = System.nanoTime();

        try {
            String content = aiChatClient.prompt()
                    // 每次调用时读取配置，管理员更新提示词后可以立即生效。
                    .system(loadSystemPrompt())
                    .user(sanitizer.sanitize(request.message()))
                    .advisors(advisor -> advisor.param(
                            ChatMemory.CONVERSATION_ID, memoryConversationId))
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("AI returned empty content");
            }
            log.info("[AI普通调用完成] userId={} durationMs={}",
                    userId, elapsedMillis(startNanos));
            return new AiChatResponseDTO(content);
        } catch (RuntimeException exception) {
            log.error("[AI普通调用失败] userId={} durationMs={} exceptionType={}",
                    userId, elapsedMillis(startNanos), exception.getClass().getSimpleName());
            throw new BizException("AI 服务暂时不可用，请稍后重试", 503);
        }
    }

    @Override
    public Flux<String> streamChat(AiChatRequestDTO request, User currentUser) {
        Long userId = requireAuthenticatedUser(currentUser);
        String memoryConversationId = buildMemoryConversationId(userId, request.conversationId());
        long startNanos = System.nanoTime();

        // Flux 是惰性执行的：真正建立 SSE 连接并订阅后，才读取提示词和调用模型。
        return Flux.defer(() -> aiChatClient.prompt()
                    .system(loadSystemPrompt())
                    .user(sanitizer.sanitize(request.message()))
                    .advisors(advisor -> advisor.param(
                            ChatMemory.CONVERSATION_ID, memoryConversationId))
                    .stream()
                    .content())
                .doOnComplete(() -> log.info(
                        "[AI流式调用完成] userId={} durationMs={}",
                        userId, elapsedMillis(startNanos)))
                .doOnError(exception -> log.error(
                        "[AI流式调用失败] userId={} durationMs={} exceptionType={}",
                        userId, elapsedMillis(startNanos),
                        exception.getClass().getSimpleName()))
                // SSE 开始输出后无法再改成普通 JSON，因此发送安全提示并结束连接。
                .onErrorResume(exception -> Flux.just(STREAM_ERROR_MESSAGE));
    }

    private String loadSystemPrompt() {
        String prompt = sysConfigService.getString(SysConfigKey.AI_CHAT_SYSTEM_PROMPT);
        if (prompt == null || prompt.isBlank()) {
            throw new BizException("AI 系统提示词未配置", 500);
        }
        return prompt;
    }

    private Long requireAuthenticatedUser(User currentUser) {
        if (currentUser == null || currentUser.getId() == null) {
            throw new BizException("请先登录", 401);
        }
        return currentUser.getId();
    }

    private String buildMemoryConversationId(Long userId, String clientConversationId) {
        // 前端会话编号前增加用户 ID，避免不同用户使用相同编号时共享对话记忆。
        return userId + ":" + clientConversationId;
    }

    private long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
