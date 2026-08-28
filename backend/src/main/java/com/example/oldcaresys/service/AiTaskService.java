package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AiTaskStatus;
import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.entity.DTO.AiTaskDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AiTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** AI 任务持久化和失败补偿状态管理。 */
@Service
public class AiTaskService {
    private final AiTaskMapper mapper;

    public AiTaskService(AiTaskMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public AiTask enqueue(Long userId, String bizType, Long bizId, String idempotencyKey) {
        AiTask existing = mapper.selectByKey(idempotencyKey);
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        AiTask task = new AiTask();
        task.setUserId(userId);
        task.setBizType(bizType);
        task.setBizId(bizId);
        task.setIdempotencyKey(idempotencyKey);
        task.setStatus(AiTaskStatus.PENDING);
        task.setRetryCount(0);
        task.setCreateTime(now);
        task.setUpdateTime(now);
        if (mapper.insertIgnore(task) == 1) {
            return task;
        }
        existing = mapper.selectByKey(idempotencyKey);
        if (existing == null) {
            throw new BizException("AI任务创建失败", 500);
        }
        return existing;
    }

    public AiTask get(Long id) {
        AiTask task = mapper.selectById(id);
        if (task == null) {
            throw new BizException("AI任务不存在", 404);
        }
        return task;
    }

    /** 抢占任务必须使用独立短事务，提交后再调用 AI，避免整个模型调用期间持有行锁。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claim(Long id) {
        return mapper.claim(id) == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSuccess(Long id) {
        mapper.markSuccess(id);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long id, Throwable error) {
        mapper.markFailed(id, safeError(error), LocalDateTime.now().plusMinutes(1));
    }

    @Transactional
    public AiTask reset(Long id, User current) {
        requireAdmin(current);
        AiTask task = get(id);
        if (!AiTaskStatus.FAILED.equals(task.getStatus())) {
            throw new BizException("只有失败的AI任务可以重试", 400);
        }
        if (mapper.reset(id) != 1) {
            throw new BizException("AI任务重置失败", 409);
        }
        return mapper.selectById(id);
    }

    public List<AiTaskDTO> list(String status, User current) {
        requireAdmin(current);
        return mapper.selectList(status == null ? null : status.trim().toUpperCase());
    }

    private String safeError(Throwable error) {
        if (error == null) {
            return "未知AI异常";
        }
        // 不保存第三方原始响应或 Prompt，只记录异常类型，避免敏感内容进入任务表。
        String value = error.getClass().getSimpleName();
        return value.length() > 500 ? value.substring(0, 500) : value;
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以管理AI补偿任务", 403);
        }
    }
}
