package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 对话消息表
 */
@Data
public class AiConversationMessage {
    /** 消息 ID */
    private Long id;
    /** 会话 ID */
    private Long sessionId;
    /** 用户 ID */
    private Long userId;
    /** 角色：user 用户/assistant 助手 */
    private String role;
    /** 消息内容 */
    private String message;
    /** 消息状态：SUCCESS 成功/INTERRUPTED 中断/FAILED 失败 */
    private String status;
    /** 失败或中断摘要 */
    private String errorMessage;
    /** AI 首字符耗时毫秒 */
    private Long firstTokenMs;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
