package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.NotificationCommand;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.NotificationTask;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationTaskService taskService;
    @Mock
    private NotificationDeliveryService deliveryService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Test
    void deliveryFailureIsRecordedAndNotThrownToCaller() {
        NotificationService service = new NotificationService(
                taskService, deliveryService, eventPublisher);
        NotificationCommand command = new NotificationCommand(
                2L, MessageType.SYSTEM, "标题", "内容", "TEST", 1L, "request-0001");
        when(taskService.enqueue(command)).thenReturn(
                new NotificationTaskResultDTO(10L, NotificationStatus.PENDING, false));
        doThrow(new RuntimeException("模拟数据库异常")).when(deliveryService).deliver(10L);
        NotificationTask failed = new NotificationTask();
        failed.setId(10L);
        failed.setStatus(NotificationStatus.FAILED);
        when(taskService.get(10L)).thenReturn(failed);

        NotificationTaskResultDTO result = service.sendNow(command);

        assertEquals(NotificationStatus.FAILED, result.status());
        verify(taskService).markFailed(org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.any(RuntimeException.class));
    }

    @Test
    void businessNotificationIsPublishedForAfterCommitHandling() {
        NotificationService service = new NotificationService(
                taskService, deliveryService, eventPublisher);
        NotificationCommand command = new NotificationCommand(
                2L, MessageType.ACTIVITY, "活动", "报名成功", "ACTIVITY_REGISTER", 7L,
                "ACTIVITY:REGISTER:7");

        service.sendAfterCommit(command);

        verify(eventPublisher).publishEvent(new NotificationEvent(command));
    }
}
