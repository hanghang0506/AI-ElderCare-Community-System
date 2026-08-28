package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDate;

/** 创建预约所需的套餐和时段数据库快照。 */
@Data
public class AppointmentBookingSourceDTO {
    private Long slotId;
    private Long packageId;
    private String packageName;
    private Integer price;
    private LocalDate appointDate;
    private String timeRange;
    private Integer maxCount;
    private Integer currentCount;
    private String slotStatus;
    private String packageStatus;
}
