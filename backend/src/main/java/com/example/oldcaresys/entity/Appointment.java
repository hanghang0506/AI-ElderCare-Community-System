package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 体检预约表
 */
@Data
public class Appointment {
    /** 预约 ID */
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 时间段 ID */
    private Long slotId;
    /** 套餐 ID */
    private Long packageId;
    /** 下单时套餐积分价格快照，取消时按该值退还，不受套餐后续改价影响。 */
    private Integer pointsCost;
    /** 客户端请求幂等 ID。 */
    private String requestId;
    /** 状态：PENDING 待确认/CONFIRMED 已确认/CANCELED 已取消/COMPLETED 已完成 */
    private String status;
    /** 取消时间。 */
    private LocalDateTime cancelTime;
    /** 取消原因。 */
    private String cancelReason;
    /** 体检报告 OSS Object Key（沿用数据库 report_url 字段） */
    private String reportUrl;
    /** 体检报告原始文件名 */
    private String reportOriginalName;
    /** 体检报告上传时间 */
    private LocalDateTime reportUploadTime;
    /** 上传管理员用户 ID */
    private Long reportUploadAdmin;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 归档时间；为 null 表示仍在当前预约列表。 */
    private LocalDateTime archivedAt;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
