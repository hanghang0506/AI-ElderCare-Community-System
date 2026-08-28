package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 管理端查看活动报名会员和签到情况。 */
@Data
public class ActivityRegistrationDTO {
    private Long registrationId;
    private Long userId;
    private String phone;
    private String realName;
    private String checkInStatus;
    private LocalDateTime checkInTime;
    private LocalDateTime registrationTime;
}
