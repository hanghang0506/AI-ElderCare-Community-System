package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AiTaskType;
import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** AI 任务统一分发器。业务处理成功前不把任务标记为 SUCCESS。 */
@Slf4j
@Service
public class AiTaskProcessor {
    private final AiTaskService taskService;
    private final AssessmentAiHandler assessmentHandler;
    private final HealthGuidanceAiHandler guidanceHandler;

    public AiTaskProcessor(AiTaskService taskService, AssessmentAiHandler assessmentHandler,
                           HealthGuidanceAiHandler guidanceHandler) {
        this.taskService = taskService;
        this.assessmentHandler = assessmentHandler;
        this.guidanceHandler = guidanceHandler;
    }

    public void process(Long taskId) {
        if (!taskService.claim(taskId)) {
            return;
        }
        AiTask task = taskService.get(taskId);
        try {
            switch (task.getBizType()) {
                case AiTaskType.ASSESSMENT_SCORE -> assessmentHandler.execute(task.getBizId());
                case AiTaskType.HEALTH_GUIDANCE -> guidanceHandler.execute(task.getBizId());
                default -> throw new BizException("不支持的AI任务类型", 500);
            }
            taskService.markSuccess(taskId);
        } catch (RuntimeException e) {
            // 业务记录和任务状态分别补偿；任一补偿失败都不能掩盖最初的 AI 异常。
            try {
                if (AiTaskType.ASSESSMENT_SCORE.equals(task.getBizType())) {
                    assessmentHandler.markFailed(task.getBizId(), e);
                } else if (AiTaskType.HEALTH_GUIDANCE.equals(task.getBizType())) {
                    guidanceHandler.markFailed(task.getBizId(), e);
                }
            } catch (RuntimeException statusError) {
                log.error("[AI业务失败状态保存失败] taskId={} bizId={} exceptionType={}",
                        taskId, task.getBizId(), statusError.getClass().getSimpleName());
            }
            try {
                taskService.markFailed(taskId, e);
            } catch (RuntimeException statusError) {
                log.error("[AI任务失败状态保存失败] taskId={} exceptionType={}",
                        taskId, statusError.getClass().getSimpleName());
            }
            log.error("[AI任务执行失败] taskId={} bizType={} bizId={} exceptionType={}",
                    taskId, task.getBizType(), task.getBizId(), e.getClass().getSimpleName());
        }
    }

    public void manualRetry(Long taskId, User current) {
        taskService.reset(taskId, current);
        process(taskId);
    }
}
