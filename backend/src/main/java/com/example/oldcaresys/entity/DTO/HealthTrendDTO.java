package com.example.oldcaresys.entity.DTO;

import java.math.BigDecimal;
import java.util.List;

/** 最近六个自然月的整体统计和趋势图数据。 */
public record HealthTrendDTO(String indicator, String startMonth, String endMonth,
                             BigDecimal average, BigDecimal max, BigDecimal min,
                             Integer sampleCount, String direction,
                             List<HealthTrendPointDTO> points) { }
