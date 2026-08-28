package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 会员“我的活动”，合并活动信息和本人的报名状态。 */
@Data
public class MyActivityDTO {
    private Long registrationId;
    private Long activityId;
    private String title;
    private String coverUrl;
    private String location;
    private LocalDateTime activityStart;
    private LocalDateTime activityEnd;
    private String activityStatus;
    private String registrationStatus;
    private String checkInStatus;
    private LocalDateTime checkInTime;
    private LocalDateTime registrationTime;
    private LocalDateTime cancelTime;
}
