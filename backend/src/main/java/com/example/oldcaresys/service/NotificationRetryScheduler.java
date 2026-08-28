package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.NotificationTaskMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** 每30秒补偿一次待处理或失败通知，单个任务最多自动尝试5次。 */
@Component
public class NotificationRetryScheduler {

    private static final int MAX_RETRY_COUNT = 5;
    private static final int FETCH_LIMIT = 200;

    private final NotificationTaskMapper taskMapper;
    private final NotificationService notificationService;

    public NotificationRetryScheduler(NotificationTaskMapper taskMapper,
                                      NotificationService notificationService) {
        this.taskMapper = taskMapper;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void retryNotifications() {
        List<Long> taskIds = taskMapper.selectDispatchableIds(
                LocalDateTime.now(), MAX_RETRY_COUNT, FETCH_LIMIT);
        for (Long taskId : taskIds) {
            notificationService.retryTask(taskId);
        }
    }
}
