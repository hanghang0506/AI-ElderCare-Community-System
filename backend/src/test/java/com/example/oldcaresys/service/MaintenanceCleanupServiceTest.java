package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AiConversationMapper;
import com.example.oldcaresys.mapper.AppointmentMapper;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.PointsMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceCleanupServiceTest {

    @Mock AiConversationMapper aiMapper;
    @Mock AppointmentMapper appointmentMapper;
    @Mock RefreshTokenMapper refreshTokenMapper;
    @Mock PointsMapper pointsMapper;
    @Mock PointsService pointsService;

    @Test
    void oneMembersPointsFailureDoesNotStopOtherMembers() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 22, 2, 0);
        when(pointsMapper.selectUsersWithDueBatches(now, 0L, 500))
                .thenReturn(List.of(10L, 20L));
        when(pointsService.expireDueForUser(10L, now)).thenReturn(2);
        when(pointsService.expireDueForUser(20L, now)).thenThrow(new RuntimeException("bad batch"));

        int affected = new PointsExpirationService(pointsMapper, pointsService).expireDue(now);

        assertEquals(2, affected);
        verify(pointsService).expireDueForUser(20L, now);
    }

    @Test
    void aiCleanupUsesSixMonthCutoffAndProcessesInBatches() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 22, 2, 30);
        when(aiMapper.deleteExpiredMessages(now.minusMonths(6), 500)).thenReturn(500, 2);
        when(aiMapper.softDeleteEmptyExpiredSessions(now.minusMonths(6), 500)).thenReturn(1);

        int affected = new AiConversationCleanupService(aiMapper).cleanup(now);

        assertEquals(503, affected);
    }

    @Test
    void appointmentArchiveOnlyUsesDatesOlderThanTwoYears() {
        LocalDate today = LocalDate.of(2026, 8, 22);
        LocalDateTime now = today.atTime(3, 0);
        when(appointmentMapper.countStaleNonTerminal(today.minusYears(2))).thenReturn(2);
        when(appointmentMapper.archiveDue(today.minusYears(2), now, 500)).thenReturn(500, 3);

        int affected = new AppointmentArchiveService(appointmentMapper).archive(today, now);

        assertEquals(503, affected);
        verify(appointmentMapper).countStaleNonTerminal(LocalDate.of(2024, 8, 22));
    }

    @Test
    void refreshTokenCleanupProcessesUntilLastPartialBatch() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 22, 3, 30);
        when(refreshTokenMapper.deleteExpired(now, 1000)).thenReturn(1000, 4);

        int affected = new RefreshTokenCleanupService(refreshTokenMapper).cleanup(now);

        assertEquals(1004, affected);
        ArgumentCaptor<LocalDateTime> time = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(refreshTokenMapper, org.mockito.Mockito.times(2)).deleteExpired(time.capture(),
                org.mockito.ArgumentMatchers.eq(1000));
        assertEquals(now, time.getAllValues().getFirst());
    }
}
