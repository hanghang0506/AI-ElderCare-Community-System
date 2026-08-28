package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.AdminDashboardDTO;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private AdminDashboardCacheService cacheService;
    @InjectMocks
    private AdminDashboardService dashboardService;

    @Test
    void memberCannotReadDashboard() {
        BizException exception = assertThrows(BizException.class,
                () -> dashboardService.summary(user("MEMBER")));

        assertEquals(403, exception.getCode());
        verifyNoInteractions(cacheService);
    }

    @Test
    void adminGetsSummaryWithShanghaiNaturalDayBoundary() {
        AdminDashboardDTO expected = new AdminDashboardDTO();
        expected.setTotalMembers(10L);
        when(cacheService.summary(any(), any())).thenReturn(expected);

        AdminDashboardDTO actual = dashboardService.summary(user("ADMIN"));

        assertSame(expected, actual);
        ArgumentCaptor<LocalDateTime> startCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(cacheService).summary(startCaptor.capture(), endCaptor.capture());
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        assertEquals(today.atStartOfDay(), startCaptor.getValue());
        assertEquals(today.plusDays(1).atStartOfDay(), endCaptor.getValue());
    }

    private User user(String role) {
        User user = new User();
        user.setId(1L);
        user.setRole(role);
        return user;
    }
}
