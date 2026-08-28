package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AiConversationMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 应用崩溃等无法触发 doFinally 的极端场景，恢复长期停留在 GENERATING 的消息。 */
@Component
public class AiConversationRecoveryScheduler {
    private final AiConversationMapper mapper;

    public AiConversationRecoveryScheduler(AiConversationMapper mapper) {
        this.mapper = mapper;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void recover() {
        mapper.interruptStaleMessages(LocalDateTime.now().minusMinutes(2));
    }
}
