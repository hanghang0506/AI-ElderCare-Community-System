package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.NotificationCommand;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.NotificationTask;
import com.example.oldcaresys.mapper.NotificationTaskMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationTaskServiceTest {

    @Mock
    private NotificationTaskMapper taskMapper;

    @Test
    void enqueueCreatesPendingTask() {
        NotificationTaskService service = new NotificationTaskService(taskMapper);
        NotificationCommand command = command("request-0001", "系统通知");
        when(taskMapper.selectEnabledMemberId(2L)).thenReturn(2L);
        doAnswer(invocation -> {
            NotificationTask task = invocation.getArgument(0);
            task.setId(10L);
            return 1;
        }).when(taskMapper).insertIgnore(any(NotificationTask.class));

        NotificationTaskResultDTO result = service.enqueue(command);

        assertEquals(10L, result.taskId());
        assertEquals(NotificationStatus.PENDING, result.status());
        assertFalse(result.duplicate());
    }

    @Test
    void sameIdempotencyKeyReturnsExistingTask() {
        NotificationTaskService service = new NotificationTaskService(taskMapper);
        NotificationTask existing = existing("request-0001", "系统通知");
        when(taskMapper.selectEnabledMemberId(2L)).thenReturn(2L);
        when(taskMapper.selectByUserAndKey(2L, "request-0001")).thenReturn(existing);

        NotificationTaskResultDTO result = service.enqueue(command("request-0001", "系统通知"));

        assertEquals(10L, result.taskId());
        assertTrue(result.duplicate());
    }

    @Test
    void reusingRequestIdForDifferentContentIsRejected() {
        NotificationTaskService service = new NotificationTaskService(taskMapper);
        NotificationTask existing = existing("request-0001", "旧标题");
        when(taskMapper.selectEnabledMemberId(2L)).thenReturn(2L);
        when(taskMapper.selectByUserAndKey(2L, "request-0001")).thenReturn(existing);

        BizException exception = assertThrows(BizException.class,
                () -> service.enqueue(command("request-0001", "新标题")));

        assertEquals(409, exception.getCode());
    }

    private NotificationCommand command(String key, String title) {
        return new NotificationCommand(2L, MessageType.SYSTEM, title, "消息内容",
                "ADMIN_PUSH", 1L, key);
    }

    private NotificationTask existing(String key, String title) {
        NotificationTask task = new NotificationTask();
        task.setId(10L);
        task.setUserId(2L);
        task.setType(MessageType.SYSTEM);
        task.setTitle(title);
        task.setContent("消息内容");
        task.setBizType("ADMIN_PUSH");
        task.setBizId(1L);
        task.setIdempotencyKey(key);
        task.setStatus(NotificationStatus.SUCCESS);
        return task;
    }
}
