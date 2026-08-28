package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 对话会话表
 */
@Data
public class AiConversationSession {
    /** 会话 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 会话名称 */
    private String sessionName;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
