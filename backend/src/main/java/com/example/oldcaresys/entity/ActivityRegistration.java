package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动报名表
 */
@Data
public class ActivityRegistration {
    /** 报名 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 活动 ID */
    private Long activityId;
    /** 报名状态：REGISTERED 已报名/CANCELLED 已取消 */
    private String registrationStatus;
    /** 签到状态：NOT_CHECKED_IN 未签到/CHECKED_IN 已签到 */
    private String checkInStatus;
    /** 签到时间 */
    private LocalDateTime checkInTime;
    /** 最近一次取消时间 */
    private LocalDateTime cancelTime;
    /** 报名时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
