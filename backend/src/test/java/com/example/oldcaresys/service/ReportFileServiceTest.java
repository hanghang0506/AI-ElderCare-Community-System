package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.Appointment;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportFileServiceTest {

    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private FileValidationService fileValidationService;
    @Mock
    private AppointmentMapper appointmentMapper;
    @Mock
    private NotificationService notificationService;
    @InjectMocks
    private ReportFileService reportFileService;

    @Test
    void memberCannotUploadReport() {
        User member = user(1L, "MEMBER");
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-".getBytes());

        BizException exception = assertThrows(BizException.class,
                () -> reportFileService.upload(1L, file, member));

        assertEquals(403, exception.getCode());
        verifyNoInteractions(appointmentMapper, fileStorageService);
    }

    @Test
    void otherMemberCannotDownloadReport() {
        Appointment appointment = appointment(1L, 10L, "report/10/2026/report.pdf");
        when(appointmentMapper.selectById(1L)).thenReturn(appointment);

        BizException exception = assertThrows(BizException.class,
                () -> reportFileService.getDownloadAccess(1L, user(20L, "MEMBER")));

        assertEquals(403, exception.getCode());
    }

    @Test
    void ownerCanReceiveFiveMinuteDownloadUrl() {
        Appointment appointment = appointment(1L, 10L, "report/10/2026/report.pdf");
        appointment.setReportOriginalName("体检报告.pdf");
        when(appointmentMapper.selectById(1L)).thenReturn(appointment);
        when(fileStorageService.createTemporaryUrl(
                "report/10/2026/report.pdf", Duration.ofMinutes(5)))
                .thenReturn("https://temporary-report");

        FileAccessDTO result = reportFileService.getDownloadAccess(1L, user(10L, "MEMBER"));

        assertEquals("https://temporary-report", result.url());
        assertEquals("体检报告.pdf", result.originalName());
    }

    @Test
    void adminCanUploadReport() {
        Appointment appointment = appointment(1L, 10L, null);
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-".getBytes());
        when(appointmentMapper.selectById(1L)).thenReturn(appointment);
        when(fileValidationService.validateReport(file))
                .thenReturn(new ValidatedUpload("report.pdf", "pdf", "application/pdf"));
        when(appointmentMapper.updateReport(eq(1L), any(), eq("report.pdf"), any(), eq(99L)))
                .thenReturn(1);
        when(fileStorageService.createTemporaryUrl(any(), eq(Duration.ofMinutes(5))))
                .thenReturn("https://temporary-report");

        FileAccessDTO result = reportFileService.upload(1L, file, user(99L, "ADMIN"));

        assertEquals("https://temporary-report", result.url());
    }

    @Test
    void deletesNewReportObjectWhenDatabaseUpdateFails() {
        Appointment appointment = appointment(1L, 10L, null);
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-".getBytes());
        when(appointmentMapper.selectById(1L)).thenReturn(appointment);
        when(fileValidationService.validateReport(file))
                .thenReturn(new ValidatedUpload("report.pdf", "pdf", "application/pdf"));
        when(appointmentMapper.updateReport(eq(1L), any(), eq("report.pdf"), any(), eq(99L)))
                .thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> reportFileService.upload(1L, file, user(99L, "ADMIN")));

        assertEquals(500, exception.getCode());
        verify(fileStorageService).delete(
                org.mockito.ArgumentMatchers.argThat(key -> key.startsWith("report/10/") && key.endsWith(".pdf")));
    }

    private User user(Long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        return user;
    }

    private Appointment appointment(Long id, Long userId, String reportKey) {
        Appointment appointment = new Appointment();
        appointment.setId(id);
        appointment.setUserId(userId);
        appointment.setReportUrl(reportKey);
        appointment.setStatus("COMPLETED");
        return appointment;
    }
}
