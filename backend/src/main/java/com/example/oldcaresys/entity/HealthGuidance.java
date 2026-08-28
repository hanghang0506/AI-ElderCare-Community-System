package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalDate;

/**
 * 健康指导表
 */
@Data
public class HealthGuidance {
    /** 指导 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 来源健康记录 ID */
    private Long healthRecordId;
    /** 异常指标 */
    private String indicator;
    /** 异常日期 */
    private LocalDate abnormalDate;
    /** 发送 AI 的最小化异常快照 JSON */
    private String triggerSnapshot;
    /** 类型：DIET 饮食/EXERCISE 运动/DAILY 作息/DATA_SUMMARY 数据小结 */
    private String type;
    /** 指导内容 */
    private String content;
    /** PENDING/SUCCESS/FAILED */
    private String status;
    /** 最近一次 AI 失败摘要 */
    private String lastError;
    /** 是否已读：0 未读/1 已读 */
    private Integer isRead;
    /** 生成时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
