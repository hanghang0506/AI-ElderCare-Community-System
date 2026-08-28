package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** 每日 03:30 清理已过期 Refresh Token。 */
@Slf4j
@Component
public class RefreshTokenCleanupScheduler {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final RefreshTokenCleanupService cleanupService;

    public RefreshTokenCleanupScheduler(RefreshTokenCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "Asia/Shanghai")
    public void cleanup() {
        try {
            int count = cleanupService.cleanup(LocalDateTime.now(ZONE));
            log.info("过期 Refresh Token 清理完成，处理数={}", count);
        } catch (Exception e) {
            log.error("过期 Refresh Token 清理失败", e);
        }
    }
}
