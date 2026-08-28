package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import com.example.oldcaresys.mapper.AdminDashboardMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 仪表盘统计的缓存查询层。
 * 单独拆成 Spring Bean，避免同类内部调用导致 @Cacheable 代理失效。
 */
@Service
public class AdminDashboardCacheService {

    private final AdminDashboardMapper dashboardMapper;

    public AdminDashboardCacheService(AdminDashboardMapper dashboardMapper) {
        this.dashboardMapper = dashboardMapper;
    }

    /** 缓存 Key 带自然日，跨天后不会命中前一天的统计。 */
    @Cacheable(cacheNames = CacheName.DASHBOARD_SUMMARY,
            key = "#todayStart.toLocalDate().toString()", sync = true)
    public AdminDashboardDTO summary(LocalDateTime todayStart, LocalDateTime tomorrowStart) {
        return dashboardMapper.selectSummary(todayStart, tomorrowStart);
    }
}
