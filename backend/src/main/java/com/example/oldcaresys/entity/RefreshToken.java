package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷新令牌表（登出/注销时物理删除，不设逻辑删除字段）
 */
@Data
public class RefreshToken {
    /** 记录 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** Refresh Token 值 */
    private String token;
    /** 过期时间 */
    private LocalDateTime expireTime;
    /** 创建时间 */
    private LocalDateTime createTime;
}
