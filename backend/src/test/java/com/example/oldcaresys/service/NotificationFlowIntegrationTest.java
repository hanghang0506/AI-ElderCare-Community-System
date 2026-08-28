package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.common.constant.NotificationStatus;
import com.example.oldcaresys.entity.DTO.AdminSendMessageDTO;
import com.example.oldcaresys.entity.DTO.MessageDTO;
import com.example.oldcaresys.entity.DTO.NotificationTaskResultDTO;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 使用真实 MySQL 验证通知任务、消息归属、已读和重复防重闭环。 */
@SpringBootTest
class NotificationFlowIntegrationTest {

    @Autowired
    private AdminNotificationService adminNotificationService;
    @Autowired
    private MemberMessageService memberMessageService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long taskId;

    @AfterEach
    void clean() {
        if (taskId != null) {
            jdbcTemplate.update("delete from message where notification_task_id = ?", taskId);
            jdbcTemplate.update("delete from notification_task where id = ?", taskId);
        }
    }

    @Test
    void singlePushCanBeReadAndRepeatedRequestDoesNotCreateDuplicateMessage() {
        List<Long> members = jdbcTemplate.queryForList("""
                select id from user
                where role = 'MEMBER' and status = 'ENABLED' and deleted = 0
                order by id limit 2
                """, Long.class);
        assertTrue(members.size() >= 2, "测试数据库至少需要两个启用会员");
        Long receiverId = members.get(0);
        Long otherId = members.get(1);
        assertNotEquals(receiverId, otherId);
        String requestId = "notification-it-" + System.nanoTime();
        AdminSendMessageDTO request = new AdminSendMessageDTO(
                receiverId, MessageType.SYSTEM, "阶段二十集成测试", "站内消息闭环测试", requestId);

        NotificationTaskResultDTO first = adminNotificationService.sendSingle(request, admin());
        taskId = first.taskId();
        NotificationTaskResultDTO repeated = adminNotificationService.sendSingle(request, admin());

        assertEquals(NotificationStatus.SUCCESS, first.status());
        assertFalse(first.duplicate());
        assertTrue(repeated.duplicate());
        assertEquals(taskId, repeated.taskId());
        Integer messageCount = jdbcTemplate.queryForObject(
                "select count(*) from message where notification_task_id = ?", Integer.class, taskId);
        assertEquals(1, messageCount);

        Long messageId = jdbcTemplate.queryForObject(
                "select id from message where notification_task_id = ?", Long.class, taskId);
        MessageDTO detail = memberMessageService.detail(member(receiverId), messageId);
        assertEquals("阶段二十集成测试", detail.getTitle());
        assertThrows(BizException.class,
                () -> memberMessageService.detail(member(otherId), messageId));

        assertTrue(memberMessageService.markRead(member(receiverId), messageId));
        Integer isRead = jdbcTemplate.queryForObject(
                "select is_read from message where id = ?", Integer.class, messageId);
        assertEquals(1, isRead);
    }

    @Test
    void rolledBackBusinessTransactionDoesNotCreateNotification() {
        Long receiverId = firstEnabledMember();
        String key = "notification-rollback-" + System.nanoTime();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            notificationService.sendAfterCommit(new com.example.oldcaresys.entity.DTO.NotificationCommand(
                    receiverId, MessageType.ACTIVITY, "报名通知", "报名成功",
                    "ACTIVITY_REGISTER", 99L, key));
            status.setRollbackOnly();
        });

        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from notification_task where user_id = ? and idempotency_key = ?",
                Integer.class, receiverId, key);
        assertEquals(0, count);
    }

    @Test
    void failedTaskCanBeManuallyCompensated() {
        Long receiverId = firstEnabledMember();
        String key = "notification-retry-" + System.nanoTime();
        jdbcTemplate.update("""
                insert into notification_task
                    (user_id, type, title, content, biz_type, biz_id, idempotency_key,
                     status, retry_count, next_retry_time, last_error)
                values (?, 'SYSTEM', '补偿测试', '补偿后应生成消息', 'TEST', 1, ?,
                        'FAILED', 5, date_add(now(), interval 1 day), '模拟失败')
                """, receiverId, key);
        taskId = jdbcTemplate.queryForObject(
                "select id from notification_task where user_id = ? and idempotency_key = ?",
                Long.class, receiverId, key);

        NotificationTaskResultDTO result = adminNotificationService.retry(taskId, admin());

        assertEquals(NotificationStatus.SUCCESS, result.status());
        Integer messageCount = jdbcTemplate.queryForObject(
                "select count(*) from message where notification_task_id = ?", Integer.class, taskId);
        assertEquals(1, messageCount);
    }

    private Long firstEnabledMember() {
        return jdbcTemplate.queryForObject("""
                select id from user
                where role = 'MEMBER' and status = 'ENABLED' and deleted = 0
                order by id limit 1
                """, Long.class);
    }

    private User admin() {
        User user = new User();
        user.setId(1L);
        user.setRole("ADMIN");
        return user;
    }

    private User member(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole("MEMBER");
        return user;
    }
}
