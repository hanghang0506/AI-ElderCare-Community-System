package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.Message;
import com.example.oldcaresys.entity.NotificationTask;
import com.example.oldcaresys.mapper.MessageMapper;
import com.example.oldcaresys.mapper.NotificationTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 把通知任务投递为站内消息；独立事务保证失败不会影响来源业务。 */
@Service
public class NotificationDeliveryService {

    private final NotificationTaskMapper taskMapper;
    private final MessageMapper messageMapper;

    public NotificationDeliveryService(NotificationTaskMapper taskMapper, MessageMapper messageMapper) {
        this.taskMapper = taskMapper;
        this.messageMapper = messageMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationTaskResultDTO deliver(Long taskId) {
        NotificationTask task = taskMapper.selectByIdForUpdate(taskId);
        if (task == null) {
            throw new BizException("通知任务不存在", 404);
        }
        if (NotificationStatus.SUCCESS.equals(task.getStatus())) {
            return new NotificationTaskResultDTO(taskId, NotificationStatus.SUCCESS, true);
        }

        LocalDateTime now = LocalDateTime.now();
        Message message = new Message();
        message.setNotificationTaskId(task.getId());
        message.setUserId(task.getUserId());
        message.setTitle(task.getTitle());
        message.setContent(task.getContent());
        message.setType(task.getType());
        message.setIsRead(0);
        message.setCreateTime(now);
        message.setUpdateTime(now);
        message.setDeleted(0);
        // task 行锁配合 message.notification_task_id 唯一索引，保证补偿重试不会重复投递。
        if (messageMapper.insert(message) != 1) {
            throw new BizException("站内消息写入失败", 500);
        }

        if (taskMapper.markSuccess(taskId) != 1) {
            throw new BizException("通知任务状态更新失败", 500);
        }
        return new NotificationTaskResultDTO(taskId, NotificationStatus.SUCCESS, false);
    }
}
