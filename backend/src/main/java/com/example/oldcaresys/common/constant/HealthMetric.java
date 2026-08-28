package com.example.oldcaresys.common.constant;

/** 支持进行六个月趋势统计的健康指标白名单。 */
public enum HealthMetric {
    SYSTOLIC,
    DIASTOLIC,
    BLOOD_SUGAR,
    HEART_RATE,
    WEIGHT,
    BMI;

    public static HealthMetric parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("健康趋势指标不能为空");
        }
        return HealthMetric.valueOf(value.trim().toUpperCase());
    }
}
