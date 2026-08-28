package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MaintenanceTaskCode;
import com.example.oldcaresys.entity.DTO.MaintenanceTaskResultDTO;
import com.example.oldcaresys.entity.DTO.RunMaintenanceTaskDTO;
import com.example.oldcaresys.entity.User;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** ADMIN 手动补偿入口，与 @Scheduled 复用同一批执行 Service。 */
@Service
public class AdminMaintenanceService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final PointsExpirationService pointsExpirationService;
    private final AiConversationCleanupService aiCleanupService;
    private final AppointmentArchiveService appointmentArchiveService;
    private final RefreshTokenCleanupService refreshTokenCleanupService;
    private final AppointmentReminderService appointmentReminderService;

    public AdminMaintenanceService(PointsExpirationService pointsExpirationService,
                                   AiConversationCleanupService aiCleanupService,
                                   AppointmentArchiveService appointmentArchiveService,
                                   RefreshTokenCleanupService refreshTokenCleanupService,
                                   AppointmentReminderService appointmentReminderService) {
        this.pointsExpirationService = pointsExpirationService;
        this.aiCleanupService = aiCleanupService;
        this.appointmentArchiveService = appointmentArchiveService;
        this.refreshTokenCleanupService = refreshTokenCleanupService;
        this.appointmentReminderService = appointmentReminderService;
    }

    public MaintenanceTaskResultDTO run(RunMaintenanceTaskDTO request, User current) {
        requireAdmin(current);
        String taskCode = normalize(request == null ? null : request.taskCode());
        LocalDateTime now = LocalDateTime.now(ZONE);
        LocalDate today = now.toLocalDate();
        int count = switch (taskCode) {
            case MaintenanceTaskCode.POINTS_EXPIRATION -> pointsExpirationService.expireDue(now);
            case MaintenanceTaskCode.AI_MESSAGE_CLEANUP -> aiCleanupService.cleanup(now);
            case MaintenanceTaskCode.APPOINTMENT_ARCHIVE -> appointmentArchiveService.archive(today, now);
            case MaintenanceTaskCode.REFRESH_TOKEN_CLEANUP -> refreshTokenCleanupService.cleanup(now);
            case MaintenanceTaskCode.APPOINTMENT_REMINDER -> appointmentReminderService.remind(today.plusDays(1));
            default -> throw new BizException("不支持的维护任务", 400);
        };
        return new MaintenanceTaskResultDTO(taskCode, count, now);
    }

    private String normalize(String taskCode) {
        if (taskCode == null || taskCode.isBlank()) {
            throw new BizException("任务编码不能为空", 400);
        }
        return taskCode.trim().toUpperCase();
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以执行系统维护任务", 403);
        }
    }
}
