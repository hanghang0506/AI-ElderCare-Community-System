package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** 每日 02:30 清理六个月前的 AI 对话数据。 */
@Slf4j
@Component
public class AiConversationCleanupScheduler {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final AiConversationCleanupService cleanupService;

    public AiConversationCleanupScheduler(AiConversationCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "Asia/Shanghai")
    public void cleanup() {
        try {
            int count = cleanupService.cleanup(LocalDateTime.now(ZONE));
            log.info("AI 历史对话清理完成，影响数={}", count);
        } catch (Exception e) {
            log.error("AI 历史对话清理失败", e);
        }
    }
}
