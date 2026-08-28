package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.entity.DTO.NotificationCommand;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.NotificationTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/** 全系统统一通知门面，业务代码只能通过这里发送站内消息。 */
@Slf4j
@Service
public class NotificationService {

    private final NotificationTaskService taskService;
    private final NotificationDeliveryService deliveryService;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(NotificationTaskService taskService,
                               NotificationDeliveryService deliveryService,
                               ApplicationEventPublisher eventPublisher) {
        this.taskService = taskService;
        this.deliveryService = deliveryService;
        this.eventPublisher = eventPublisher;
    }

    /** 管理员主动推送等没有主业务事务的场景，创建任务后立即尝试投递。 */
    public NotificationTaskResultDTO sendNow(NotificationCommand command) {
        NotificationTaskResultDTO queued = taskService.enqueue(command);
        try {
            NotificationTaskResultDTO delivered = deliveryService.deliver(queued.taskId());
            return new NotificationTaskResultDTO(
                    delivered.taskId(), delivered.status(), queued.duplicate());
        } catch (Exception e) {
            taskService.markFailed(queued.taskId(), e);
            log.error("站内通知投递失败，taskId={}, userId={}",
                    queued.taskId(), command.userId(), e);
            NotificationTask failed = taskService.get(queued.taskId());
            return new NotificationTaskResultDTO(
                    queued.taskId(), failed == null ? "FAILED" : failed.getStatus(), queued.duplicate());
        }
    }

    /**
     * 预约、报名等事务内调用此方法；监听器只在主事务提交后执行，通知失败无法回滚主业务。
     */
    public void sendAfterCommit(NotificationCommand command) {
        eventPublisher.publishEvent(new NotificationEvent(command));
    }

    public NotificationTaskResultDTO retryTask(Long taskId) {
        try {
            return deliveryService.deliver(taskId);
        } catch (Exception e) {
            taskService.markFailed(taskId, e);
            log.error("补偿投递站内通知失败，taskId={}", taskId, e);
            NotificationTask failed = taskService.get(taskId);
            return new NotificationTaskResultDTO(
                    taskId, failed == null ? "FAILED" : failed.getStatus(), false);
        }
    }

    public void notifyAppointmentAfterCommit(Long userId, Long appointmentId,
                                             String event, String title, String content) {
        sendAfterCommit(new NotificationCommand(userId, MessageType.APPOINTMENT, title, content,
                "APPOINTMENT_" + event, appointmentId,
                "APPOINTMENT:" + event + ":" + appointmentId));
    }

    public void notifyActivityAfterCommit(Long userId, Long registrationId,
                                          String event, String title, String content) {
        sendAfterCommit(new NotificationCommand(userId, MessageType.ACTIVITY, title, content,
                "ACTIVITY_" + event, registrationId,
                "ACTIVITY:" + event + ":" + registrationId));
    }

    public void notifyHealthReminderAfterCommit(Long userId, Long reminderId,
                                                String title, String content) {
        sendAfterCommit(new NotificationCommand(userId, MessageType.HEALTH_REMINDER, title, content,
                "HEALTH_REMINDER", reminderId, "HEALTH_REMINDER:" + reminderId));
    }
}
