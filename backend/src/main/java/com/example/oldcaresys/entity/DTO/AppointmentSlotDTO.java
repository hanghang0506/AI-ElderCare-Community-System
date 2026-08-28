package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDate;

/** 可预约时段返回模型。 */
@Data
public class AppointmentSlotDTO {
    private Long id;
    private Long packageId;
    private String packageName;
    private LocalDate appointDate;
    private String timeRange;
    private Integer maxCount;
    private Integer currentCount;
    private Integer remainingCount;
    private String status;
}
