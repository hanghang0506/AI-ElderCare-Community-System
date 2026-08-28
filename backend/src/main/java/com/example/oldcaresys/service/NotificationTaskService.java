package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.NotificationCommand;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.NotificationTask;
import com.example.oldcaresys.mapper.NotificationTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 通知任务持久化服务。使用 REQUIRES_NEW 与预约、报名等主事务隔离。
 */
@Service
public class NotificationTaskService {

    private final NotificationTaskMapper taskMapper;

    public NotificationTaskService(NotificationTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationTaskResultDTO enqueue(NotificationCommand command) {
        validate(command);
        if (taskMapper.selectEnabledMemberId(command.userId()) == null) {
            throw new BizException("接收会员不存在或已禁用", 404);
        }

        NotificationTask existing = taskMapper.selectByUserAndKey(
                command.userId(), command.idempotencyKey());
        if (existing != null) {
            validateSameRequest(existing, command);
            return result(existing, true);
        }

        LocalDateTime now = LocalDateTime.now();
        NotificationTask task = new NotificationTask();
        task.setUserId(command.userId());
        task.setType(command.type().trim().toUpperCase());
        task.setTitle(command.title().trim());
        task.setContent(command.content().trim());
        task.setBizType(normalizeNullable(command.bizType()));
        task.setBizId(command.bizId());
        task.setIdempotencyKey(command.idempotencyKey().trim());
        task.setStatus(NotificationStatus.PENDING);
        task.setRetryCount(0);
        task.setCreateTime(now);
        task.setUpdateTime(now);

        if (taskMapper.insertIgnore(task) == 1) {
            return result(task, false);
        }
        // 两个并发请求可能同时通过前置查询，唯一索引只允许一个成功。
        existing = taskMapper.selectByUserAndKey(command.userId(), command.idempotencyKey().trim());
        if (existing == null) {
            throw new BizException("通知任务创建失败", 500);
        }
        validateSameRequest(existing, command);
        return result(existing, true);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long taskId, Throwable error) {
        String message = error == null ? "未知投递异常" : error.getMessage();
        if (message == null || message.isBlank()) {
            message = error == null ? "未知投递异常" : error.getClass().getSimpleName();
        }
        if (message.length() > 1000) {
            message = message.substring(0, 1000);
        }
        taskMapper.markFailed(taskId, message, LocalDateTime.now().plusMinutes(1));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationTask resetForManualRetry(Long taskId) {
        NotificationTask task = taskMapper.selectByIdForUpdate(taskId);
        if (task == null) {
            throw new BizException("通知任务不存在", 404);
        }
        if (!NotificationStatus.FAILED.equals(task.getStatus())) {
            throw new BizException("只有失败任务可以手动补偿", 400);
        }
        if (taskMapper.resetForRetry(taskId) != 1) {
            throw new BizException("通知任务重置失败", 500);
        }
        task.setStatus(NotificationStatus.PENDING);
        task.setRetryCount(0);
        return task;
    }

    public NotificationTask get(Long taskId) {
        return taskMapper.selectById(taskId);
    }

    private void validate(NotificationCommand command) {
        if (command == null || command.userId() == null) {
            throw new BizException("通知接收会员不能为空", 400);
        }
        if (!MessageType.isSupported(command.type() == null
                ? null : command.type().trim().toUpperCase())) {
            throw new BizException("不支持的消息类型", 400);
        }
        if (command.title() == null || command.title().isBlank() || command.title().length() > 200) {
            throw new BizException("消息标题不能为空且不能超过200字", 400);
        }
        if (command.content() == null || command.content().isBlank() || command.content().length() > 5000) {
            throw new BizException("消息内容不能为空且不能超过5000字", 400);
        }
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()
                || command.idempotencyKey().length() > 100) {
            throw new BizException("通知幂等键不能为空且不能超过100位", 400);
        }
    }

    /** 同一个幂等键只能代表同一份内容，误复用时明确拒绝而不是静默返回旧消息。 */
    private void validateSameRequest(NotificationTask existing, NotificationCommand command) {
        if (!Objects.equals(existing.getType(), command.type().trim().toUpperCase())
                || !Objects.equals(existing.getTitle(), command.title().trim())
                || !Objects.equals(existing.getContent(), command.content().trim())
                || !Objects.equals(existing.getBizType(), normalizeNullable(command.bizType()))
                || !Objects.equals(existing.getBizId(), command.bizId())) {
            throw new BizException("相同requestId不能用于不同的消息内容", 409);
        }
    }

    private NotificationTaskResultDTO result(NotificationTask task, boolean duplicate) {
        return new NotificationTaskResultDTO(task.getId(), task.getStatus(), duplicate);
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
