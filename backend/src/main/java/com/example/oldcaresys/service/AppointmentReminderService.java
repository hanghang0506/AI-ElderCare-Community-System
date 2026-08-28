package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.AppointmentDetailDTO;
import com.example.oldcaresys.mapper.AppointmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/** 查询指定日期的已确认预约并创建幂等提醒任务。 */
@Slf4j
@Service
public class AppointmentReminderService {

    private final AppointmentMapper mapper;
    private final NotificationService notificationService;

    public AppointmentReminderService(AppointmentMapper mapper,
                                      NotificationService notificationService) {
        this.mapper = mapper;
        this.notificationService = notificationService;
    }

    public int remind(LocalDate appointmentDate) {
        int submitted = 0;
        for (AppointmentDetailDTO appointment : mapper.selectConfirmedByDate(appointmentDate)) {
            try {
                // event 中包含预约日期，相同预约当天重复执行仍只有一条通知任务。
                notificationService.notifyAppointmentAfterCommit(
                        appointment.getUserId(), appointment.getId(),
                        "REMINDER_" + appointmentDate,
                        "明日体检提醒",
                        "你预约的“" + appointment.getPackageName() + "”将在明日 "
                                + appointment.getTimeRange() + " 进行，请按时到场。");
                submitted++;
            } catch (Exception e) {
                // 单个预约失败不中断其他会员的提醒。
                log.error("创建预约提醒任务失败 appointmentId={}", appointment.getId(), e);
            }
        }
        return submitted;
    }
}
