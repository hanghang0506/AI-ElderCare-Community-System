package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 会员本人健康记录返回模型，不暴露 userId。 */
@Data
public class HealthRecordDTO {
    private Long id;
    private Integer systolic;
    private Integer diastolic;
    private BigDecimal bloodSugar;
    private Integer heartRate;
    private BigDecimal weight;
    private BigDecimal bmi;
    private String memo;
    private LocalDateTime recordedAt;
    private LocalDateTime createTime;
}
