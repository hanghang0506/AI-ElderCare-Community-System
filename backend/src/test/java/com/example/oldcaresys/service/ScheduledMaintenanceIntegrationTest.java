package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AppointmentMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 用真实 MySQL 验证清理、归档和重复执行的幂等性。 */
@SpringBootTest
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ScheduledMaintenanceIntegrationTest {

    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired AiConversationCleanupService aiCleanupService;
    @Autowired AppointmentArchiveService archiveService;
    @Autowired RefreshTokenCleanupService refreshCleanupService;
    @Autowired AppointmentMapper appointmentMapper;

    @BeforeAll
    void migrate() throws Exception {
        Path migration = Path.of(System.getProperty("user.dir"), "..", "db", "migration",
                "V28__scheduled_maintenance.sql").normalize();
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new EncodedResource(new FileSystemResource(migration), StandardCharsets.UTF_8));
        }
    }

    @Test
    void repeatedMaintenanceDoesNotRepeatDeleteOrArchive() {
        LocalDate today = LocalDate.of(2026, 8, 22);
        LocalDateTime now = today.atTime(12, 0);
        String suffix = UUID.randomUUID().toString();
        long userId = insertMember(suffix);
        long packageId = insertPackage(suffix);
        long completedSlotId = insertSlot(packageId, today.minusYears(3), "09:00-10:00");
        long pendingSlotId = insertSlot(packageId, today.minusYears(3), "10:00-11:00");
        long completedAppointmentId = insertAppointment(
                userId, completedSlotId, packageId, "COMPLETED", "report/" + userId + "/old.pdf");
        long pendingAppointmentId = insertAppointment(
                userId, pendingSlotId, packageId, "PENDING", null);

        long emptyOldSession = insertSession(userId, "old-empty-" + suffix, now.minusMonths(8));
        insertAiMessage(emptyOldSession, userId, now.minusMonths(8));
        long activeSession = insertSession(userId, "active-" + suffix, now);
        insertAiMessage(activeSession, userId, now.minusMonths(8));
        long currentMessageId = insertAiMessage(activeSession, userId, now.minusDays(1));

        String expiredToken = "expired-" + suffix;
        String validToken = "valid-" + suffix;
        insertRefreshToken(userId, expiredToken, now.minusDays(1));
        insertRefreshToken(userId, validToken, now.plusDays(1));

        assertTrue(aiCleanupService.cleanup(now) >= 3);
        assertEquals(0, aiCleanupService.cleanup(now));
        assertEquals(0, count("select count(*) from ai_conversation_message where session_id=? and create_time<?",
                activeSession, now.minusMonths(6)));
        assertEquals(1, count("select count(*) from ai_conversation_message where id=?", currentMessageId));
        assertEquals(1, count("select deleted from ai_conversation_session where id=?", emptyOldSession));

        assertTrue(archiveService.archive(today, now) >= 1);
        assertEquals(0, archiveService.archive(today, now));
        assertNotNull(value("select archived_at from appointment where id=?", LocalDateTime.class,
                completedAppointmentId));
        assertNull(value("select archived_at from appointment where id=?", LocalDateTime.class,
                pendingAppointmentId));
        assertEquals(1, appointmentMapper.selectMemberList(userId, null, false).size());
        assertEquals(1, appointmentMapper.selectMemberList(userId, null, true).size());
        assertNotNull(appointmentMapper.selectMemberDetail(completedAppointmentId, userId));
        assertEquals("report/" + userId + "/old.pdf",
                appointmentMapper.selectById(completedAppointmentId).getReportUrl());

        assertTrue(refreshCleanupService.cleanup(now) >= 1);
        assertEquals(0, refreshCleanupService.cleanup(now));
        assertEquals(0, count("select count(*) from refresh_token where token=?", expiredToken));
        assertEquals(1, count("select count(*) from refresh_token where token=?", validToken));
    }

    private long insertMember(String suffix) {
        String phone = "17" + Math.abs(suffix.hashCode()) + System.nanoTime();
        phone = phone.substring(0, Math.min(phone.length(), 20));
        jdbcTemplate.update("insert into user(phone,password,status,role,deleted) values(?,'test','ENABLED','MEMBER',0)", phone);
        return value("select id from user where phone=?", Long.class, phone);
    }

    private long insertPackage(String suffix) {
        String name = "maintenance-" + suffix;
        jdbcTemplate.update("insert into appointment_package(name,price,status,deleted) values(?,100,'ENABLED',0)", name);
        return value("select id from appointment_package where name=?", Long.class, name);
    }

    private long insertSlot(long packageId, LocalDate date, String range) {
        jdbcTemplate.update("insert into appointment_slot(package_id,appoint_date,time_range,max_count,current_count,status,deleted) "
                        + "values(?,?,?,10,1,'CLOSED',0)", packageId, date, range);
        return value("select id from appointment_slot where package_id=? and appoint_date=? and time_range=?",
                Long.class, packageId, date, range);
    }

    private long insertAppointment(long userId, long slotId, long packageId, String status, String reportUrl) {
        String requestId = UUID.randomUUID().toString();
        jdbcTemplate.update("insert into appointment(user_id,slot_id,package_id,points_cost,request_id,status,report_url,deleted) "
                        + "values(?,?,?,?,?,?,?,0)", userId, slotId, packageId, 100, requestId, status, reportUrl);
        return value("select id from appointment where user_id=? and request_id=?", Long.class, userId, requestId);
    }

    private long insertSession(long userId, String name, LocalDateTime time) {
        jdbcTemplate.update("insert into ai_conversation_session(user_id,session_name,create_time,update_time,deleted) "
                + "values(?,?,?,?,0)", userId, name, time, time);
        return value("select id from ai_conversation_session where session_name=?", Long.class, name);
    }

    private long insertAiMessage(long sessionId, long userId, LocalDateTime time) {
        jdbcTemplate.update("insert into ai_conversation_message(session_id,user_id,role,message,status,create_time,update_time,deleted) "
                + "values(?,?,'user','test','SUCCESS',?,?,0)", sessionId, userId, time, time);
        return value("select max(id) from ai_conversation_message where session_id=?", Long.class, sessionId);
    }

    private void insertRefreshToken(long userId, String token, LocalDateTime expireTime) {
        jdbcTemplate.update("insert into refresh_token(user_id,token,expire_time,create_time) values(?,?,?,now())",
                userId, token, expireTime);
    }

    private int count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    private <T> T value(String sql, Class<T> type, Object... args) {
        return jdbcTemplate.queryForObject(sql, type, args);
    }
}
