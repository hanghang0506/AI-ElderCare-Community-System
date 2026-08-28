package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import com.example.oldcaresys.mapper.AdminDashboardMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 连接当前开发库，用独立抽样 SQL 核对仪表盘五项统计。 */
@SpringBootTest
class AdminDashboardMapperIntegrationTest {

    @Autowired
    private AdminDashboardMapper dashboardMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void summaryMatchesIndependentDatabaseCounts() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        AdminDashboardDTO actual = dashboardMapper.selectSummary(start, end);

        assertNotNull(actual);
        assertEquals(count("select count(*) from user where role='MEMBER' and deleted=0"),
                actual.getTotalMembers());
        assertEquals(countBetween("select count(*) from user where role='MEMBER' and deleted=0 "
                        + "and create_time>=? and create_time<?", start, end),
                actual.getTodayNewMembers());
        assertEquals(countBetween("select count(*) from appointment where deleted=0 "
                        + "and create_time>=? and create_time<?", start, end),
                actual.getTodayAppointments());
        assertEquals(countBetween("select count(*) from activity_registration where deleted=0 "
                        + "and create_time>=? and create_time<?", start, end),
                actual.getTodayActivityRegistrations());
        assertEquals(count("select count(*) from appointment where deleted=0 "
                        + "and status in ('PENDING','CONFIRMED')"),
                actual.getPendingAppointments());
    }

    private Long count(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    private Long countBetween(String sql, LocalDateTime start, LocalDateTime end) {
        return jdbcTemplate.queryForObject(sql, Long.class, start, end);
    }
}
