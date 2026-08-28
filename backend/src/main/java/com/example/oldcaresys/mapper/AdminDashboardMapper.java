package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/** 仪表盘聚合统计，只查计数字段，不加载业务实体。 */
@Mapper
public interface AdminDashboardMapper {

    AdminDashboardDTO selectSummary(@Param("todayStart") LocalDateTime todayStart,
                                    @Param("tomorrowStart") LocalDateTime tomorrowStart);
}
