package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.ActivityStatus;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.DTO.ActivityCheckInResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityCancellationResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationResultDTO;
import com.example.oldcaresys.entity.DTO.AdminActivitySaveDTO;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 阶段二十一：使用真实 MySQL/Redis 验证活动主流程、缓存失效和并发安全。 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ActivityFlowIntegrationTest {

    @Autowired
    private DataSource dataSource;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private AdminActivityService adminActivityService;
    @Autowired
    private MemberActivityService memberActivityService;
    @Autowired
    private CacheManager cacheManager;

    private final List<Long> testUserIds = new CopyOnWriteArrayList<>();
    private final List<Long> testActivityIds = new CopyOnWriteArrayList<>();
    private final AtomicInteger phoneSequence = new AtomicInteger();

    @BeforeAll
    void applyV21Migration() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            for (String migrationName : List.of("V21__community_activity.sql", "V31__activity_cancellation.sql")) {
                Path migration = Path.of(System.getProperty("user.dir"), "..", "db", "migration",
                        migrationName).normalize();
                ScriptUtils.executeSqlScript(connection,
                        new EncodedResource(new FileSystemResource(migration), StandardCharsets.UTF_8));
            }
        }
    }

    @AfterEach
    void cleanTestData() {
        for (Long userId : testUserIds) {
            jdbcTemplate.update("delete from message where user_id = ?", userId);
            jdbcTemplate.update("delete from notification_task where user_id = ?", userId);
            jdbcTemplate.update("delete from points_batch where user_id = ?", userId);
            jdbcTemplate.update("delete from points_ledger where user_id = ?", userId);
        }
        for (Long activityId : testActivityIds) {
            jdbcTemplate.update("delete from activity_registration where activity_id = ?", activityId);
            jdbcTemplate.update("delete from community_activity where id = ?", activityId);
        }
        for (Long userId : testUserIds) {
            jdbcTemplate.update("delete from user where id = ?", userId);
        }
        testUserIds.clear();
        testActivityIds.clear();
        clearActivityCaches();
    }

    @Test
    void adminLifecycleAndMemberVisibilityAreEnforced() {
        User admin = adminUser();
        User member = createMember();
        LocalDateTime now = LocalDateTime.now();
        AdminActivitySaveDTO dto = new AdminActivitySaveDTO(
                "阶段21管理测试", null, "活动说明", "社区一楼",
                now.minusHours(1), now.plusHours(2),
                now.plusHours(3), now.plusHours(5), 20, ActivityStatus.DRAFT);

        ActivityDTO created = adminActivityService.create(dto, admin);
        testActivityIds.add(created.getId());
        assertEquals(ActivityStatus.DRAFT, created.getStatus());
        assertEquals(0, created.getCurrentParticipants());

        BizException hidden = assertThrows(BizException.class,
                () -> memberActivityService.detail(member, created.getId()));
        assertEquals(404, hidden.getCode());

        ActivityDTO published = adminActivityService.updateStatus(
                created.getId(), ActivityStatus.REGISTRATING, admin);
        assertEquals(ActivityStatus.REGISTRATING, published.getStatus());
        assertEquals(created.getId(), memberActivityService.detail(member, created.getId()).getId());

        BizException forbidden = assertThrows(BizException.class,
                () -> adminActivityService.list(null, 1, 10, member));
        assertEquals(403, forbidden.getCode());
    }

    @Test
    void concurrentRegistrationNeverExceedsCapacityAndEvictsDetailCache() throws Exception {
        Long activityId = insertActivity(ActivityStatus.REGISTRATING, 3,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(4));
        List<User> members = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            members.add(createMember());
        }

        // 先缓存人数为 0 的详情，报名成功后必须由 @CacheEvict 清掉旧值。
        assertEquals(0, memberActivityService.detail(members.getFirst(), activityId)
                .getCurrentParticipants());

        AtomicInteger successes = new AtomicInteger();
        AtomicInteger full = new AtomicInteger();
        List<User> successfulMembers = new CopyOnWriteArrayList<>();
        runConcurrently(members.size(), index -> {
            try {
                ActivityRegistrationResultDTO result = memberActivityService.register(
                        members.get(index), activityId);
                assertFalse(result.duplicate());
                successes.incrementAndGet();
                successfulMembers.add(members.get(index));
            } catch (BizException e) {
                if (e.getCode() == 409 && "活动报名人数已满".equals(e.getMessage())) {
                    full.incrementAndGet();
                    return;
                }
                throw e;
            }
        });

        assertEquals(3, successes.get());
        assertEquals(17, full.get());
        assertEquals(3, jdbcTemplate.queryForObject(
                "select current_participants from community_activity where id = ?",
                Integer.class, activityId));
        assertEquals(3, jdbcTemplate.queryForObject(
                "select count(*) from activity_registration where activity_id = ? and deleted = 0",
                Integer.class, activityId));
        assertEquals(3, memberActivityService.detail(members.getFirst(), activityId)
                .getCurrentParticipants());

        BizException duplicate = assertThrows(BizException.class,
                () -> memberActivityService.register(successfulMembers.getFirst(), activityId));
        assertEquals(409, duplicate.getCode());
        assertEquals(3, jdbcTemplate.queryForObject(
                "select count(*) from notification_task where biz_type = 'ACTIVITY_REGISTER' "
                        + "and biz_id in (select id from activity_registration where activity_id = ?)",
                Integer.class, activityId));
    }

    @Test
    void concurrentCheckInOnlyGrantsPointsAndNotificationOnce() throws Exception {
        User member = createMember();
        Long activityId = insertActivity(ActivityStatus.IN_PROGRESS, 10,
                LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(1),
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1));
        jdbcTemplate.update("update community_activity set current_participants = 1 where id = ?", activityId);
        jdbcTemplate.update("""
                insert into activity_registration
                    (user_id, activity_id, check_in_status, create_time, update_time, deleted)
                values (?, ?, 'NOT_CHECKED_IN', now(), now(), 0)
                """, member.getId(), activityId);
        Long registrationId = jdbcTemplate.queryForObject(
                "select id from activity_registration where user_id = ? and activity_id = ?",
                Long.class, member.getId(), activityId);

        AtomicInteger firstGrant = new AtomicInteger();
        AtomicInteger duplicates = new AtomicInteger();
        runConcurrently(8, index -> {
            ActivityCheckInResultDTO result = memberActivityService.checkIn(member, activityId);
            assertNotNull(result.checkInTime());
            if (result.pointsDuplicate()) {
                duplicates.incrementAndGet();
            } else {
                firstGrant.incrementAndGet();
            }
        });

        int configuredReward = Integer.parseInt(jdbcTemplate.queryForObject(
                "select config_value from sys_config where config_key = 'checkin_bonus_points'",
                String.class));
        assertEquals(1, firstGrant.get());
        assertEquals(7, duplicates.get());
        assertEquals("CHECKED_IN", jdbcTemplate.queryForObject(
                "select check_in_status from activity_registration where id = ?",
                String.class, registrationId));
        assertEquals(configuredReward, jdbcTemplate.queryForObject(
                "select points from user where id = ?", Integer.class, member.getId()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from points_ledger where idempotency_key = ?",
                Integer.class, "CHECKIN:" + registrationId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from notification_task where user_id = ? "
                        + "and idempotency_key = ?",
                Integer.class, member.getId(), "ACTIVITY:CHECK_IN:" + registrationId));

        ActivityCheckInResultDTO retry = memberActivityService.checkIn(member, activityId);
        assertTrue(retry.pointsDuplicate());
        assertEquals(configuredReward, retry.balanceAfter());
    }

    @Test
    void cancellationReleasesCapacityAndAllowsReregistration() {
        User member = createMember();
        Long activityId = insertActivity(ActivityStatus.REGISTRATING, 2,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(4));

        ActivityRegistrationResultDTO registered = memberActivityService.register(member, activityId);
        assertEquals(1, registered.currentParticipants());

        ActivityCancellationResultDTO cancelled = memberActivityService.cancel(member, activityId);
        assertEquals(0, cancelled.currentParticipants());
        assertEquals("CANCELLED", jdbcTemplate.queryForObject(
                "select registration_status from activity_registration where id = ?",
                String.class, registered.registrationId()));
        assertFalse(memberActivityService.registrationStatus(member, activityId).registered());

        ActivityRegistrationResultDTO registeredAgain = memberActivityService.register(member, activityId);
        assertEquals(registered.registrationId(), registeredAgain.registrationId());
        assertEquals(1, registeredAgain.currentParticipants());
        assertEquals("REGISTERED", jdbcTemplate.queryForObject(
                "select registration_status from activity_registration where id = ?",
                String.class, registered.registrationId()));
    }

    private User createMember() {
        String phone = String.format("17%09d",
                Math.floorMod(System.currentTimeMillis() + phoneSequence.incrementAndGet(), 1_000_000_000L));
        jdbcTemplate.update("""
                insert into user(phone, password, member_level, points, status, role, deleted)
                values (?, 'test-only', 'NORMAL', 0, 'ENABLED', 'MEMBER', 0)
                """, phone);
        Long userId = jdbcTemplate.queryForObject(
                "select id from user where phone = ?", Long.class, phone);
        testUserIds.add(userId);
        User user = new User();
        user.setId(userId);
        user.setPhone(phone);
        user.setRole("MEMBER");
        return user;
    }

    private User adminUser() {
        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");
        return admin;
    }

    private Long insertActivity(String status, int capacity,
                                LocalDateTime registrationStart, LocalDateTime registrationEnd,
                                LocalDateTime activityStart, LocalDateTime activityEnd) {
        jdbcTemplate.update("""
                insert into community_activity
                    (title, content, location, registration_start, registration_end,
                     activity_start, activity_end, max_participants, current_participants,
                     status, deleted)
                values (?, '并发测试活动内容', '并发测试活动室', ?, ?, ?, ?, ?, 0, ?, 0)
                """, "阶段21测试-" + System.nanoTime(), registrationStart, registrationEnd,
                activityStart, activityEnd, capacity, status);
        Long id = jdbcTemplate.queryForObject(
                "select max(id) from community_activity where title like '阶段21测试-%'",
                Long.class);
        testActivityIds.add(id);
        return id;
    }

    private void clearActivityCaches() {
        if (cacheManager.getCache(CacheName.ACTIVITY_LIST) != null) {
            cacheManager.getCache(CacheName.ACTIVITY_LIST).clear();
        }
        if (cacheManager.getCache(CacheName.ACTIVITY_DETAIL) != null) {
            cacheManager.getCache(CacheName.ACTIVITY_DETAIL).clear();
        }
    }

    private void runConcurrently(int taskCount, ThrowingIntConsumer action) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(taskCount);
        CountDownLatch ready = new CountDownLatch(taskCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < taskCount; i++) {
                int index = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    action.accept(index);
                    return null;
                }));
            }
            ready.await(5, TimeUnit.SECONDS);
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface ThrowingIntConsumer {
        void accept(int index) throws Exception;
    }
}
