package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.math.BigDecimal;

/** MyBatis 健康指标统计中间结果。 */
@Data
public class HealthMetricAggregateDTO {
    private String monthKey;
    private BigDecimal averageValue;
    private BigDecimal maxValue;
    private BigDecimal minValue;
    private Integer sampleCount;
}
