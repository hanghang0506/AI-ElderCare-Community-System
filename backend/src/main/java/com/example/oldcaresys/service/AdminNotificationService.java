package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.AdminBatchSendMessageDTO;
import com.example.oldcaresys.entity.DTO.AdminSendMessageDTO;
import com.example.oldcaresys.entity.DTO.BatchNotificationResultDTO;
import com.example.oldcaresys.entity.DTO.NotificationCommand;
import com.example.oldcaresys.entity.DTO.NotificationTaskDTO;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.NotificationTaskMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 管理员消息推送、任务查询和失败补偿。 */
@Service
public class AdminNotificationService {

    private final NotificationService notificationService;
    private final NotificationTaskService taskService;
    private final NotificationTaskMapper taskMapper;

    public AdminNotificationService(NotificationService notificationService,
                                    NotificationTaskService taskService,
                                    NotificationTaskMapper taskMapper) {
        this.notificationService = notificationService;
        this.taskService = taskService;
        this.taskMapper = taskMapper;
    }

    public NotificationTaskResultDTO sendSingle(AdminSendMessageDTO dto, User current) {
        requireAdmin(current);
        return notificationService.sendNow(new NotificationCommand(
                dto.userId(), normalize(dto.type()), dto.title(), dto.content(),
                "ADMIN_PUSH", current.getId(), dto.requestId().trim()));
    }

    public BatchNotificationResultDTO sendBatch(AdminBatchSendMessageDTO dto, User current) {
        requireAdmin(current);
        String type = normalizeType(dto.type());
        List<Long> userIds = resolveTargets(dto);
        int accepted = 0;
        int duplicate = 0;
        int failed = 0;
        for (Long userId : userIds) {
            NotificationTaskResultDTO result = notificationService.sendNow(new NotificationCommand(
                    userId, type, dto.title(), dto.content(),
                    "ADMIN_BATCH_PUSH", current.getId(), dto.requestId().trim() + ":" + userId));
            if (result.duplicate()) {
                duplicate++;
            } else {
                accepted++;
            }
            if (NotificationStatus.FAILED.equals(result.status())) {
                failed++;
            }
        }
        return new BatchNotificationResultDTO(userIds.size(), accepted, duplicate, failed);
    }

    public PageInfo<NotificationTaskDTO> tasks(String status, Long userId,
                                                int pageNum, int pageSize, User current) {
        requireAdmin(current);
        String normalizedStatus = normalizeStatus(status);
        validatePage(pageNum, pageSize);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(taskMapper.selectTaskList(normalizedStatus, userId));
    }

    public PageInfo<NotificationTaskDTO> failures(Long userId, int pageNum,
                                                   int pageSize, User current) {
        return tasks(NotificationStatus.FAILED, userId, pageNum, pageSize, current);
    }

    public NotificationTaskResultDTO retry(Long taskId, User current) {
        requireAdmin(current);
        taskService.resetForManualRetry(taskId);
        return notificationService.retryTask(taskId);
    }

    private List<Long> resolveTargets(AdminBatchSendMessageDTO dto) {
        boolean all = Boolean.TRUE.equals(dto.allEnabledMembers());
        Set<Long> requested = dto.userIds() == null
                ? Set.of() : new LinkedHashSet<>(dto.userIds());
        if ((all && !requested.isEmpty()) || (!all && requested.isEmpty())) {
            throw new BizException("全部会员和指定会员必须且只能选择一种", 400);
        }
        if (all) {
            return taskMapper.selectAllEnabledMemberIds();
        }
        if (requested.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BizException("会员ID不合法", 400);
        }
        List<Long> enabled = taskMapper.selectEnabledMemberIds(List.copyOf(requested));
        if (enabled.size() != requested.size()) {
            Set<Long> invalid = new LinkedHashSet<>(requested);
            invalid.removeAll(enabled);
            throw new BizException("以下会员不存在或已禁用：" + invalid, 400);
        }
        return enabled;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!NotificationStatus.PENDING.equals(normalized)
                && !NotificationStatus.SUCCESS.equals(normalized)
                && !NotificationStatus.FAILED.equals(normalized)) {
            throw new BizException("不支持的通知任务状态", 400);
        }
        return normalized;
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }

    private String normalizeType(String value) {
        String normalized = normalize(value);
        if (!MessageType.isSupported(normalized)) {
            throw new BizException("不支持的消息类型", 400);
        }
        return normalized;
    }

    private void validatePage(int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以管理站内通知", 403);
        }
    }
}
