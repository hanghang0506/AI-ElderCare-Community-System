package com.example.oldcaresys.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/** 每天 09:00 提醒次日已确认的体检预约；通知幂等键确保重复调度不重复推送。 */
@Slf4j
@Component
public class AppointmentReminderScheduler {
    private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private final AppointmentReminderService reminderService;
    public AppointmentReminderScheduler(AppointmentReminderService reminderService){this.reminderService=reminderService;}
    /** 每小时检查一次，应用错过 09:00 启动时仍可补发；通知唯一键防止重复。 */
    @Scheduled(cron="0 5 * * * *",zone="Asia/Shanghai")
    public void remindTomorrow(){
        try {
            int count=reminderService.remind(LocalDate.now(ZONE).plusDays(1));
            log.info("次日预约提醒检查完成，候选数={}",count);
        } catch (Exception e) {
            log.error("次日预约提醒任务执行失败",e);
        }
    }
}
