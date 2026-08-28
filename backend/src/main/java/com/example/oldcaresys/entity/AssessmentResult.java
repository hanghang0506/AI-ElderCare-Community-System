package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评测结果表
 */
@Data
public class AssessmentResult {
    /** 评测结果 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 问卷 ID */
    private Long questionnaireId;
    /** 客户端请求幂等 ID */
    private String requestId;
    /** 答案快照 JSON */
    private String answers;
    /** AI 评分（百分制） */
    private Integer aiScore;
    /** AI 建议 */
    private String aiSuggestion;
    /** PENDING/SUCCESS/FAILED */
    private String status;
    /** 最近一次 AI 失败摘要 */
    private String lastError;
    /** AI 评分完成时间 */
    private LocalDateTime completedTime;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
