package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** 每日 03:00 归档两年前已结束的历史预约。 */
@Slf4j
@Component
public class AppointmentArchiveScheduler {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final AppointmentArchiveService archiveService;

    public AppointmentArchiveScheduler(AppointmentArchiveService archiveService) {
        this.archiveService = archiveService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Shanghai")
    public void archive() {
        try {
            int count = archiveService.archive(LocalDate.now(ZONE), LocalDateTime.now(ZONE));
            log.info("历史预约归档完成，处理数={}", count);
        } catch (Exception e) {
            log.error("历史预约归档失败", e);
        }
    }
}
