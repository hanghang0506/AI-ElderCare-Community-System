package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.HealthRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HealthGuidanceCreationServiceTest {
    private final HealthGuidanceCreationService service =
            new HealthGuidanceCreationService(null, null, null, null, null, null);

    @Test
    void normalBoundaryValuesDoNotTrigger() {
        HealthRecord record = record(139, 89, "6.1", 100, "23.9");
        assertTrue(service.findAbnormalMetrics(record).isEmpty());
    }

    @Test
    void configuredAbnormalBoundariesTriggerExpectedIndicators() {
        HealthRecord record = record(140, 90, "6.2", 101, "24.0");
        Set<String> indicators = service.findAbnormalMetrics(record).stream()
                .map(HealthGuidanceCreationService.AbnormalMetric::indicator)
                .collect(Collectors.toSet());

        assertEquals(Set.of("SYSTOLIC", "DIASTOLIC", "BLOOD_SUGAR", "HEART_RATE", "BMI"),
                indicators);
    }

    private HealthRecord record(int systolic, int diastolic, String sugar,
                                int heartRate, String bmi) {
        HealthRecord value = new HealthRecord();
        value.setSystolic(systolic);
        value.setDiastolic(diastolic);
        value.setBloodSugar(new BigDecimal(sugar));
        value.setHeartRate(heartRate);
        value.setBmi(new BigDecimal(bmi));
        return value;
    }
}
