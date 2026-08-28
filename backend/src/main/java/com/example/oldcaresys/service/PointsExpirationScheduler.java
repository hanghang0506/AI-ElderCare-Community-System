package com.example.oldcaresys.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
/** 每天分批清理已到期积分；永久历史批次 expires_at 为 null，因此不会被处理。 */
@Component
public class PointsExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PointsExpirationScheduler.class);
    private final PointsExpirationService expirationService;

    public PointsExpirationScheduler(PointsExpirationService expirationService) {
        this.expirationService = expirationService;
    }

    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Shanghai")
    public void expirePoints() {
        try {
            int count = expirationService.expireDue(LocalDateTime.now());
            log.info("到期积分任务完成，处理批次数={}", count);
        } catch (Exception e) {
            log.error("到期积分任务执行失败", e);
        }
    }
}
