package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.AppointmentDetailDTO;
import com.example.oldcaresys.mapper.AppointmentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentReminderServiceTest {
    @Mock AppointmentMapper mapper;
    @Mock NotificationService notificationService;

    @Test
    void oneFailedReminderDoesNotStopOtherAppointments() {
        LocalDate tomorrow = LocalDate.of(2026, 8, 23);
        AppointmentDetailDTO first = appointment(1L, 10L, "09:00-10:00");
        AppointmentDetailDTO second = appointment(2L, 20L, "10:00-11:00");
        when(mapper.selectConfirmedByDate(tomorrow)).thenReturn(List.of(first, second));
        doThrow(new RuntimeException("database unavailable"))
                .when(notificationService).notifyAppointmentAfterCommit(
                        10L, 1L, "REMINDER_2026-08-23", "明日体检提醒",
                        "你预约的“基础套餐”将在明日 09:00-10:00 进行，请按时到场。");

        int submitted = new AppointmentReminderService(mapper, notificationService).remind(tomorrow);

        assertEquals(1, submitted);
        verify(notificationService).notifyAppointmentAfterCommit(
                20L, 2L, "REMINDER_2026-08-23", "明日体检提醒",
                "你预约的“基础套餐”将在明日 10:00-11:00 进行，请按时到场。");
    }

    private AppointmentDetailDTO appointment(Long id, Long userId, String timeRange) {
        AppointmentDetailDTO value = new AppointmentDetailDTO();
        value.setId(id);
        value.setUserId(userId);
        value.setPackageName("基础套餐");
        value.setTimeRange(timeRange);
        return value;
    }
}
