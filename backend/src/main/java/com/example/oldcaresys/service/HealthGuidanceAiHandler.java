package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.HealthGuidance;
import com.example.oldcaresys.mapper.HealthGuidanceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HealthGuidanceAiHandler {
    private final HealthGuidanceMapper mapper;
    private final AiGenerationService aiGenerationService;
    private final HealthGuidanceCompletionService completionService;

    public HealthGuidanceAiHandler(HealthGuidanceMapper mapper,
                                   AiGenerationService aiGenerationService,
                                   HealthGuidanceCompletionService completionService) {
        this.mapper = mapper;
        this.aiGenerationService = aiGenerationService;
        this.completionService = completionService;
    }

    public void execute(Long guidanceId) {
        HealthGuidance guidance = mapper.selectById(guidanceId);
        if (guidance == null) {
            throw new BizException("健康指导不存在", 404);
        }
        String content = "SUCCESS".equals(guidance.getStatus()) ? guidance.getContent()
                : aiGenerationService.generateHealthGuidance(guidance.getTriggerSnapshot());
        completionService.complete(guidanceId, content);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long guidanceId, Throwable error) {
        String type = error == null ? "UnknownAiException" : error.getClass().getSimpleName();
        mapper.markFailed(guidanceId, type);
    }
}
