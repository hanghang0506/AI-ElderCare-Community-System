package com.example.oldcaresys.entity.DTO;

import java.math.BigDecimal;

/** 单个月份的指标统计；没有样本时各统计值为 null。 */
public record HealthTrendPointDTO(String month, BigDecimal average, BigDecimal max,
                                  BigDecimal min, Integer sampleCount) { }
