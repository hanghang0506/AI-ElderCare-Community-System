package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.AdminAdjustPointsDTO;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 使用真实 MySQL 并发事务验证不会超扣和丢失更新。 */
@SpringBootTest
class PointsServiceConcurrencyTest {

    @Autowired
    private PointsService pointsService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long testUserId;

    @AfterEach
    void cleanTestData() {
        if (testUserId != null) {
            jdbcTemplate.update("delete from points_batch where user_id = ?", testUserId);
            jdbcTemplate.update("delete from points_ledger where user_id = ?", testUserId);
            jdbcTemplate.update("delete from user where id = ?", testUserId);
        }
    }

    @Test
    void concurrentChangesDoNotOverdrawOrLoseUpdates() throws Exception {
        String phone = "199" + System.currentTimeMillis();
        jdbcTemplate.update("""
                insert into user(phone, password, member_level, points, status, role, deleted)
                values (?, 'test-only', 'NORMAL', 0, 'ENABLED', 'MEMBER', 0)
                """, phone);
        testUserId = jdbcTemplate.queryForObject(
                "select id from user where phone = ?", Long.class, phone);

        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");
        pointsService.adjustByAdmin(testUserId,
                new AdminAdjustPointsDTO(100, "并发测试初始积分", "concurrency-initial"), admin);

        AtomicInteger successes = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        runConcurrently(10, index -> {
            try {
                pointsService.adjustByAdmin(testUserId,
                        new AdminAdjustPointsDTO(-30, "并发扣减测试",
                                "concurrency-deduct-" + index), admin);
                successes.incrementAndGet();
            } catch (BizException e) {
                if (e.getCode() == 400 && "积分余额不足".equals(e.getMessage())) {
                    insufficient.incrementAndGet();
                    return;
                }
                throw e;
            }
        });

        assertEquals(3, successes.get());
        assertEquals(7, insufficient.get());
        assertEquals(10, currentBalance());

        runConcurrently(10, index -> pointsService.adjustByAdmin(testUserId,
                new AdminAdjustPointsDTO(10, "并发增加测试",
                        "concurrency-add-" + index), admin));

        assertEquals(110, currentBalance());
        Integer ledgerSum = jdbcTemplate.queryForObject(
                "select coalesce(sum(change_amount), 0) from points_ledger where user_id = ?",
                Integer.class, testUserId);
        assertEquals(110, ledgerSum);
    }

    private int currentBalance() {
        return jdbcTemplate.queryForObject(
                "select points from user where id = ?", Integer.class, testUserId);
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
                future.get(15, TimeUnit.SECONDS);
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
