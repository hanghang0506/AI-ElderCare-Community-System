package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 主事务提交后创建并投递通知；无事务调用时也会直接处理。 */
@Slf4j
@Component
public class NotificationEventListener {

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotification(NotificationEvent event) {
        try {
            notificationService.sendNow(event.command());
        } catch (Exception e) {
            // 即便任务表本身暂时不可用，异常也只记录日志，不会反向影响已提交的主业务。
            log.error("事务提交后创建通知任务失败，userId={}, key={}",
                    event.command().userId(), event.command().idempotencyKey(), e);
        }
    }
}
