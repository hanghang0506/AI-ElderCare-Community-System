package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 管理端首页的固定五项核心统计。 */
@Data
@Schema(description = "管理端仪表盘核心统计，缓存最多延迟约 30 秒")
public class AdminDashboardDTO {
    /** 全部未删除会员，包含已禁用会员。 */
    @Schema(description = "会员总数，包含已禁用会员", example = "100")
    private Long totalMembers;
    /** 今日新注册会员数。 */
    @Schema(description = "今日新增会员数", example = "3")
    private Long todayNewMembers;
    /** 今日新建预约数。 */
    @Schema(description = "今日新创建预约数", example = "8")
    private Long todayAppointments;
    /** 今日活动报名数。 */
    @Schema(description = "今日活动报名数", example = "12")
    private Long todayActivityRegistrations;
    /** 待完成预约：PENDING + CONFIRMED。 */
    @Schema(description = "PENDING 和 CONFIRMED 预约数", example = "6")
    private Long pendingAppointments;
}
