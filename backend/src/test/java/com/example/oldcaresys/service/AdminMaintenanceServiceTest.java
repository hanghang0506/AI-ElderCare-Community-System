package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MaintenanceTaskCode;
import com.example.oldcaresys.entity.DTO.MaintenanceTaskResultDTO;
import com.example.oldcaresys.entity.DTO.RunMaintenanceTaskDTO;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminMaintenanceServiceTest {
    @Mock PointsExpirationService pointsExpirationService;
    @Mock AiConversationCleanupService aiCleanupService;
    @Mock AppointmentArchiveService appointmentArchiveService;
    @Mock RefreshTokenCleanupService refreshTokenCleanupService;
    @Mock AppointmentReminderService appointmentReminderService;
    @InjectMocks AdminMaintenanceService maintenanceService;

    @Test
    void memberCannotRunMaintenanceTask() {
        BizException exception = assertThrows(BizException.class, () -> maintenanceService.run(
                new RunMaintenanceTaskDTO(MaintenanceTaskCode.REFRESH_TOKEN_CLEANUP), user("MEMBER")));

        assertEquals(403, exception.getCode());
        verifyNoInteractions(refreshTokenCleanupService, pointsExpirationService, aiCleanupService,
                appointmentArchiveService, appointmentReminderService);
    }

    @Test
    void adminCanRunSameRefreshCleanupUsedByScheduler() {
        when(refreshTokenCleanupService.cleanup(any())).thenReturn(7);

        MaintenanceTaskResultDTO result = maintenanceService.run(
                new RunMaintenanceTaskDTO("refresh_token_cleanup"), user("ADMIN"));

        assertEquals(MaintenanceTaskCode.REFRESH_TOKEN_CLEANUP, result.taskCode());
        assertEquals(7, result.processedCount());
    }

    @Test
    void unsupportedTaskCodeIsRejected() {
        BizException exception = assertThrows(BizException.class, () -> maintenanceService.run(
                new RunMaintenanceTaskDTO("DROP_DATABASE"), user("ADMIN")));
        assertEquals(400, exception.getCode());
    }

    private User user(String role) {
        User user = new User();
        user.setId(1L);
        user.setRole(role);
        return user;
    }
}
