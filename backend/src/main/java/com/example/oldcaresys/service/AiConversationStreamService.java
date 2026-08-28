package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.AiMessageStatus;
import com.example.oldcaresys.entity.DTO.AiStreamContext;
import com.example.oldcaresys.mapper.AiConversationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.SignalType;

import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/** SSE 生命周期持久化：成功、超时、失败和客户端取消都会结束 GENERATING 消息。 */
@Slf4j
@Service
public class AiConversationStreamService {
    private static final Duration BUSINESS_TIMEOUT = Duration.ofSeconds(60);
    private static final String SAFE_ERROR = "[AI 服务暂时不可用，请稍后重试]";

    private final AiGenerationService aiGenerationService;
    private final AiConversationMapper mapper;

    public AiConversationStreamService(AiGenerationService aiGenerationService,
                                       AiConversationMapper mapper) {
        this.aiGenerationService = aiGenerationService;
        this.mapper = mapper;
    }

    public Flux<String> stream(AiStreamContext context) {
        StringBuilder received = new StringBuilder();
        AtomicBoolean finalized = new AtomicBoolean(false);
        AtomicLong firstTokenMs = new AtomicLong(-1);
        AtomicLong startNanos = new AtomicLong();

        return Flux.defer(() -> {
                    startNanos.set(System.nanoTime());
                    return aiGenerationService.streamConversation(context.history(), context.userMessage())
                            .handle((chunk, sink) -> {
                                if (elapsedSeconds(startNanos.get()) >= BUSINESS_TIMEOUT.toSeconds()) {
                                    sink.error(new TimeoutException("AI total timeout"));
                                    return;
                                }
                                sink.next(chunk);
                            })
                            .cast(String.class)
                            .doOnNext(chunk -> {
                                if (firstTokenMs.compareAndSet(-1,
                                        (System.nanoTime() - startNanos.get()) / 1_000_000)) {
                                    log.info("[AI首字符] userId={} sessionId={} firstTokenMs={}",
                                            context.userId(), context.sessionId(), firstTokenMs.get());
                                }
                                received.append(chunk);
                            });
                })
                .timeout(BUSINESS_TIMEOUT)
                .doOnComplete(() -> {
                    if (elapsedSeconds(startNanos.get()) >= BUSINESS_TIMEOUT.toSeconds()) {
                        finish(context, received, AiMessageStatus.FAILED,
                                "AiTimeout60Seconds", firstTokenMs, finalized);
                    } else if (received.isEmpty()) {
                        finish(context, received, AiMessageStatus.FAILED,
                                "EmptyAiResponse", firstTokenMs, finalized);
                    } else {
                        finish(context, received, AiMessageStatus.SUCCESS,
                                null, firstTokenMs, finalized);
                    }
                })
                .doOnError(error -> finish(context, received, AiMessageStatus.FAILED,
                        error instanceof TimeoutException ? "AiTimeout60Seconds"
                                : error.getClass().getSimpleName(),
                        firstTokenMs, finalized))
                .doFinally(signal -> {
                    if (signal == SignalType.CANCEL) {
                        finish(context, received, AiMessageStatus.INTERRUPTED,
                                "ClientDisconnected", firstTokenMs, finalized);
                    }
                })
                .onErrorResume(error -> Flux.just(SAFE_ERROR));
    }

    private void finish(AiStreamContext context, StringBuilder received, String status,
                        String errorMessage, AtomicLong firstTokenMs, AtomicBoolean finalized) {
        if (!finalized.compareAndSet(false, true)) {
            return;
        }
        try {
            mapper.finishAssistantMessage(context.assistantMessageId(), context.userId(),
                    received.toString(), status, errorMessage,
                    firstTokenMs.get() < 0 ? null : firstTokenMs.get());
            mapper.touchSession(context.sessionId(), context.userId());
        } catch (RuntimeException databaseError) {
            log.error("[AI消息状态保存失败] userId={} sessionId={} messageId={} exceptionType={}",
                    context.userId(), context.sessionId(), context.assistantMessageId(),
                    databaseError.getClass().getSimpleName());
        }
    }

    private long elapsedSeconds(long startNanos) {
        return startNanos == 0 ? 0 : (System.nanoTime() - startNanos) / 1_000_000_000;
    }
}
