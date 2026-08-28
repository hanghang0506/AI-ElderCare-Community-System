package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.AssessmentResult;
import com.example.oldcaresys.entity.DTO.AiAssessmentOutputDTO;
import com.example.oldcaresys.mapper.AssessmentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.LocalDateTime;

/** AI 已返回后，在同一数据库事务中保存结果并发放幂等积分。 */
@Service
public class AssessmentCompletionService {
    private final AssessmentMapper mapper;
    private final PointsService pointsService;

    public AssessmentCompletionService(AssessmentMapper mapper, PointsService pointsService) {
        this.mapper = mapper;
        this.pointsService = pointsService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(Long resultId, AiAssessmentOutputDTO output) {
        AssessmentResult result = mapper.selectById(resultId);
        if (result == null) {
            throw new BizException("健康评测结果不存在", 404);
        }
        if (!"SUCCESS".equals(result.getStatus())) {
            // 条件更新返回 0 可能是另一个幂等执行者已经完成，不能把成功结果误判为失败。
            mapper.markSuccess(resultId, output.score(), output.suggestion(), LocalDateTime.now());
        }
        // resultId 是积分幂等键，任务重放也不会重复赠送。
        pointsService.grantAssessmentBonus(resultId);
    }
}
