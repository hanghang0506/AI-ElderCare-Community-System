package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import com.example.oldcaresys.entity.User;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** 管理端仪表盘业务入口，统一处理权限和中国时区的“今日”边界。 */
@Service
public class AdminDashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final AdminDashboardCacheService cacheService;

    public AdminDashboardService(AdminDashboardCacheService cacheService) {
        this.cacheService = cacheService;
    }

    public AdminDashboardDTO summary(User current) {
        requireAdmin(current);
        LocalDate today = LocalDate.now(ZONE);
        LocalDateTime todayStart = today.atStartOfDay();
        return cacheService.summary(todayStart, today.plusDays(1).atStartOfDay());
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以查看仪表盘", 403);
        }
    }
}
