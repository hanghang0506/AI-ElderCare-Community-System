package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志表
 */
@Data
public class Log {
    /** 日志 ID */
    private Long id;
    /** 模块：user/member/health 等 */
    private String module;
    /** 操作描述 */
    private String action;
    /** 操作人 */
    private String operator;
    /** 类名.方法名 */
    private String method;
    /** 目标 ID */
    private String targetId;
    /** 入参 JSON */
    private String args;
    /** 返回值 JSON */
    private String result;
    /** 是否成功：0 失败/1 成功 */
    private Integer success;
    /** 错误信息 */
    private String errMsg;
    /** 耗时（毫秒） */
    private Integer costMs;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
