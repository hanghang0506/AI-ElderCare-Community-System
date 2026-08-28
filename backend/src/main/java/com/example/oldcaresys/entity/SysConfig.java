package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置表
 */
@Data
public class SysConfig {
    /** 配置 ID */
    private Long id;
    /** 配置键 */
    private String configKey;
    /** 配置值 */
    private String configValue;
    /** 配置描述 */
    private String description;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
