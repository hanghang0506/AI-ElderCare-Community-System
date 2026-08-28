package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.CreateHealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthTrendDTO;
import com.example.oldcaresys.entity.User;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 阶段二十三：使用真实 MySQL 验证 BMI、本人归属、历史分页和六个月趋势。 */
@SpringBootTest
class HealthRecordFlowIntegrationTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final AtomicInteger PHONE_SEQUENCE = new AtomicInteger();

    @Autowired
    private MemberHealthRecordService service;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    private final List<Long> testUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long userId : testUserIds) {
            jdbcTemplate.update("delete from health_record where user_id=?", userId);
            jdbcTemplate.update("delete from user where id=?", userId);
        }
        testUserIds.clear();
    }

    @Test
    void bmiAndOwnershipAreCalculatedAndEnforced() {
        User owner = createMember(new BigDecimal("170.0"));
        User other = createMember(new BigDecimal("168.0"));
        HealthRecordDTO created = service.create(new CreateHealthRecordDTO(
                128, 82, new BigDecimal("6.2"), 76, new BigDecimal("65.0"),
                "早餐前测量", LocalDateTime.now(ZONE).minusMinutes(1)), owner);

        assertEquals(new BigDecimal("22.5"), created.getBmi());
        assertEquals(new BigDecimal("65.0"), created.getWeight());
        assertEquals(created.getId(), service.detail(created.getId(), owner).getId());

        BizException forbiddenAsNotFound = assertThrows(BizException.class,
                () -> service.detail(created.getId(), other));
        assertEquals(404, forbiddenAsNotFound.getCode());

        PageInfo<HealthRecordDTO> history = service.history(1, 10, owner);
        assertEquals(1, history.getTotal());
        assertEquals(created.getId(), history.getList().getFirst().getId());
    }

    @Test
    void missingHeightAndIncompleteBloodPressureAreRejected() {
        User noHeight = createMember(null);
        CreateHealthRecordDTO dto = new CreateHealthRecordDTO(
                null, null, null, null, new BigDecimal("65.0"), null, null);
        BizException missingHeight = assertThrows(BizException.class, () -> service.create(dto, noHeight));
        assertEquals(400, missingHeight.getCode());

        User member = createMember(new BigDecimal("170.0"));
        CreateHealthRecordDTO incompletePressure = new CreateHealthRecordDTO(
                120, null, null, null, new BigDecimal("65.0"), null, null);
        BizException pressure = assertThrows(BizException.class,
                () -> service.create(incompletePressure, member));
        assertEquals(400, pressure.getCode());
    }

    @Test
    void sixCalendarMonthsAreFilledAndStatisticsAreCorrect() {
        User member = createMember(new BigDecimal("170.0"));
        YearMonth current = YearMonth.now(ZONE);
        LocalDateTime previousMonth = current.minusMonths(1).atDay(15).atTime(8, 0);
        LocalDateTime currentMonth = current.atDay(10).atTime(8, 0);

        createWeightRecord(member, "50.0", previousMonth);
        createWeightRecord(member, "60.0", currentMonth);
        createWeightRecord(member, "70.0", currentMonth.plusDays(1));

        HealthTrendDTO trend = service.trend("weight", member);
        assertEquals("WEIGHT", trend.indicator());
        assertEquals(new BigDecimal("60.0"), trend.average());
        assertEquals(new BigDecimal("70.0"), trend.max());
        assertEquals(new BigDecimal("50.0"), trend.min());
        assertEquals(3, trend.sampleCount());
        assertEquals("UP", trend.direction());
        assertEquals(6, trend.points().size());
        assertTrue(trend.points().stream().filter(point -> point.sampleCount() == 0)
                .allMatch(point -> point.average() == null));
        assertNull(trend.points().getFirst().average());
    }

    private void createWeightRecord(User member, String weight, LocalDateTime time) {
        service.create(new CreateHealthRecordDTO(
                null, null, null, null, new BigDecimal(weight), null, time), member);
    }

    private User createMember(BigDecimal height) {
        String phone = "17" + String.format("%09d",
                Math.floorMod(System.nanoTime() + PHONE_SEQUENCE.incrementAndGet(), 1_000_000_000L));
        jdbcTemplate.update("""
                insert into user(phone,password,height,member_level,points,status,role,deleted)
                values(?,'test-only',?,'NORMAL',0,'ENABLED','MEMBER',0)
                """, phone, height);
        Long id = jdbcTemplate.queryForObject("select id from user where phone=?", Long.class, phone);
        testUserIds.add(id);
        User member = new User();
        member.setId(id);
        member.setRole("MEMBER");
        return member;
    }
}
