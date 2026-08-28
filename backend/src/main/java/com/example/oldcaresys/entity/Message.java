package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内消息表
 */
@Data
public class Message {
    /** 消息 ID */
    private Long id;
    /** 通知任务 ID，用于失败重试时防止重复生成消息 */
    private Long notificationTaskId;
    /** 用户 ID */
    private Long userId;
    /** 消息标题 */
    private String title;
    /** 消息内容 */
    private String content;
    /** 消息类型：APPOINTMENT 预约/ACTIVITY 活动/SYSTEM 系统/HEALTH_REMINDER 健康提醒 */
    private String type;
    /** 是否已读：0 未读/1 已读 */
    private Integer isRead;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
