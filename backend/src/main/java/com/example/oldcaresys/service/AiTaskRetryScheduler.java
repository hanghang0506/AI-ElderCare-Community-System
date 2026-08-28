package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AiTaskMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/** 每分钟补偿失败任务；单个任务最多自动失败五次。 */
@Component
@Slf4j
@ConditionalOnProperty(prefix = "app.ai", name = "retry-enabled",
        havingValue = "true", matchIfMissing = true)
public class AiTaskRetryScheduler {
    private final AiTaskMapper mapper;
    private final AiTaskProcessor processor;

    public AiTaskRetryScheduler(AiTaskMapper mapper, AiTaskProcessor processor) {
        this.mapper = mapper;
        this.processor = processor;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void retry() {
        try {
            mapper.recoverStaleProcessing(LocalDateTime.now().minusMinutes(5));
        } catch (RuntimeException e) {
            // 恢复扫描失败不影响本轮仍可见的 PENDING/FAILED 任务继续执行。
            log.error("[AI停滞任务恢复失败] exceptionType={}", e.getClass().getSimpleName());
        }
        for (Long taskId : mapper.selectDispatchableIds(LocalDateTime.now(), 5, 100)) {
            try {
                processor.process(taskId);
            } catch (RuntimeException e) {
                // 单个任务异常不能中断后续任务补偿。
                log.error("[AI任务定时补偿异常] taskId={} exceptionType={}",
                        taskId, e.getClass().getSimpleName());
            }
        }
    }
}
