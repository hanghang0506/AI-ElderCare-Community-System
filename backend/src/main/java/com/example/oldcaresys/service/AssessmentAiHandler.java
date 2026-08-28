package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.AssessmentResult;
import com.example.oldcaresys.entity.DTO.AiAssessmentOutputDTO;
import com.example.oldcaresys.mapper.AssessmentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 评测 AI 调用不放在保存答卷的事务中，外部失败不会回滚答卷。 */
@Service
public class AssessmentAiHandler {
    private final AssessmentMapper mapper;
    private final AiGenerationService aiGenerationService;
    private final AssessmentCompletionService completionService;

    public AssessmentAiHandler(AssessmentMapper mapper, AiGenerationService aiGenerationService,
                               AssessmentCompletionService completionService) {
        this.mapper = mapper;
        this.aiGenerationService = aiGenerationService;
        this.completionService = completionService;
    }

    public void execute(Long resultId) {
        AssessmentResult result = mapper.selectById(resultId);
        if (result == null) {
            throw new BizException("健康评测结果不存在", 404);
        }
        AiAssessmentOutputDTO output = aiGenerationService.scoreAssessment(result.getAnswers());
        completionService.complete(resultId, output);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long resultId, Throwable error) {
        String type = error == null ? "UnknownAiException" : error.getClass().getSimpleName();
        mapper.markFailed(resultId, type);
    }
}
