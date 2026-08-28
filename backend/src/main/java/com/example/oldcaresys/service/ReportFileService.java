package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentStatus;
import com.example.oldcaresys.entity.Appointment;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** 体检报告上传与归属校验下载业务。 */
@Slf4j
@Service
public class ReportFileService {

    private static final Duration REPORT_URL_VALIDITY = Duration.ofMinutes(5);
    private final FileStorageService fileStorageService;
    private final FileValidationService fileValidationService;
    private final AppointmentMapper appointmentMapper;
    private final NotificationService notificationService;

    public ReportFileService(FileStorageService fileStorageService,
                             FileValidationService fileValidationService,
                             AppointmentMapper appointmentMapper,
                             NotificationService notificationService) {
        this.fileStorageService = fileStorageService;
        this.fileValidationService = fileValidationService;
        this.appointmentMapper = appointmentMapper;
        this.notificationService = notificationService;
    }

    public FileAccessDTO upload(Long appointmentId, MultipartFile file, User currentUser) {
        requireAdmin(currentUser);
        Appointment appointment = requiredAppointment(appointmentId);
        if (!AppointmentStatus.COMPLETED.equals(appointment.getStatus())) {
            throw new BizException("只有已完成的体检预约可以上传报告", 409);
        }
        ValidatedUpload validated = fileValidationService.validateReport(file);
        int year = LocalDate.now(ZoneId.of("Asia/Shanghai")).getYear();
        String objectKey = "report/" + appointment.getUserId() + "/" + year + "/"
                + UUID.randomUUID() + ".pdf";

        try (InputStream inputStream = file.getInputStream()) {
            fileStorageService.upload(inputStream, file.getSize(), validated.contentType(), objectKey);
        } catch (IOException e) {
            throw new BizException("读取体检报告失败", 400);
        }

        try {
            int updated = appointmentMapper.updateReport(
                    appointmentId, objectKey, validated.originalName(), LocalDateTime.now(), currentUser.getId());
            if (updated == 0) {
                throw new BizException("体检报告信息保存失败", 500);
            }
        } catch (RuntimeException e) {
            safeDeleteNewObject(objectKey);
            throw e;
        }

        if (isOwnedReportKey(appointment.getReportUrl(), appointment.getUserId())) {
            safeDeleteOldObject(appointment.getReportUrl());
        }
        // 报告保存成功后再发通知；投递失败只进入补偿任务，不影响报告业务结果。
        notificationService.notifyAppointmentAfterCommit(appointment.getUserId(), appointmentId,
                "REPORT_READY", "体检报告已生成", "你的体检报告已经上传，可在我的预约中查看和下载。");
        return createAccess(objectKey, validated.originalName());
    }

    public FileAccessDTO getDownloadAccess(Long appointmentId, User currentUser) {
        if (currentUser == null || currentUser.getId() == null) {
            throw new BizException("用户身份无效", 401);
        }
        Appointment appointment = requiredAppointment(appointmentId);
        boolean admin = "ADMIN".equals(currentUser.getRole());
        boolean owner = currentUser.getId().equals(appointment.getUserId());
        if (!admin && !owner) {
            throw new BizException("只能下载本人的体检报告", 403);
        }
        if (!isOwnedReportKey(appointment.getReportUrl(), appointment.getUserId())) {
            throw new BizException("体检报告尚未上传", 404);
        }
        return createAccess(appointment.getReportUrl(), appointment.getReportOriginalName());
    }

    private FileAccessDTO createAccess(String objectKey, String originalName) {
        String url = fileStorageService.createTemporaryUrl(objectKey, REPORT_URL_VALIDITY);
        return new FileAccessDTO(url, LocalDateTime.now().plus(REPORT_URL_VALIDITY), originalName);
    }

    private Appointment requiredAppointment(Long appointmentId) {
        if (appointmentId == null) {
            throw new BizException("预约 ID 不能为空", 400);
        }
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) {
            throw new BizException("预约不存在", 404);
        }
        return appointment;
    }

    private void requireAdmin(User currentUser) {
        if (currentUser == null || currentUser.getId() == null || !"ADMIN".equals(currentUser.getRole())) {
            throw new BizException("仅管理员可以上传体检报告", 403);
        }
    }

    private boolean isOwnedReportKey(String objectKey, Long userId) {
        return objectKey != null && objectKey.startsWith("report/" + userId + "/");
    }

    private void safeDeleteNewObject(String objectKey) {
        try {
            fileStorageService.delete(objectKey);
        } catch (Exception cleanupError) {
            log.error("报告数据库保存失败，且新 OSS 对象清理失败 objectKey={}", objectKey, cleanupError);
        }
    }

    private void safeDeleteOldObject(String objectKey) {
        try {
            fileStorageService.delete(objectKey);
        } catch (Exception cleanupError) {
            log.warn("旧报告 OSS 对象清理失败 objectKey={}", objectKey, cleanupError);
        }
    }
}
