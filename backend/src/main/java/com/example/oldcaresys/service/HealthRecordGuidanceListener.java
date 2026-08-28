package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 健康记录已提交后再判断异常，指导失败不会回滚原始健康记录。 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "health-guidance-enabled",
        havingValue = "true", matchIfMissing = true)
public class HealthRecordGuidanceListener {
    private final HealthGuidanceCreationService creationService;

    public HealthRecordGuidanceListener(HealthGuidanceCreationService creationService) {
        this.creationService = creationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(HealthRecordCreatedEvent event) {
        try {
            creationService.createForRecord(event.recordId(), event.userId());
        } catch (RuntimeException e) {
            log.error("[健康异常任务创建失败] recordId={} userId={} exceptionType={}",
                    event.recordId(), event.userId(), e.getClass().getSimpleName());
        }
    }
}
