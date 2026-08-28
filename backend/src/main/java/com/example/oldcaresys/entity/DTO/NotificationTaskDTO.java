package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 管理端通知任务查询结果。 */
@Data
public class NotificationTaskDTO {
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String bizType;
    private Long bizId;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastError;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
