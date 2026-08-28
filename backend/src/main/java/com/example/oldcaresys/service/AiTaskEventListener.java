package com.example.oldcaresys.service;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(prefix = "app.ai", name = "immediate-execution-enabled",
        havingValue = "true", matchIfMissing = true)
public class AiTaskEventListener {
    private final AiTaskProcessor processor;

    public AiTaskEventListener(AiTaskProcessor processor) {
        this.processor = processor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async("aiTaskExecutor")
    public void handle(AiTaskCreatedEvent event) {
        processor.process(event.taskId());
    }
}
