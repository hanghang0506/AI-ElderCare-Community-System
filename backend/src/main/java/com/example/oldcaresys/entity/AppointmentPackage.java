package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 体检套餐表
 */
@Data
public class AppointmentPackage {
    /** 套餐 ID */
    private Long id;
    /** 套餐名称 */
    private String name;
    /** 封面图 URL */
    private String coverUrl;
    /** 套餐描述 */
    private String description;
    /** 价格（积分抵扣） */
    private Integer price;
    /** 适合人群 */
    private String suitablePeople;
    /** 包含项目列表 JSON */
    private String items;
    /** 状态：ENABLED/DISABLED */
    private String status;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
