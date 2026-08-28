package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 预约列表和详情返回模型。 */
@Data
public class AppointmentDetailDTO {
    private Long id;
    private Long userId;
    private String phone;
    private String realName;
    private Long slotId;
    private Long packageId;
    private String packageName;
    private Integer pointsCost;
    private LocalDate appointDate;
    private String timeRange;
    private String status;
    private String cancelReason;
    private LocalDateTime cancelTime;
    private boolean reportAvailable;
    private String reportOriginalName;
    private LocalDateTime reportUploadTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private LocalDateTime archivedAt;
}
