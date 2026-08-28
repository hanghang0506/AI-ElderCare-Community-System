package com.example.oldcaresys.service;

import com.example.oldcaresys.common.constant.AiTaskType;
import com.example.oldcaresys.common.constant.AiTaskStatus;
import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.entity.HealthGuidance;
import com.example.oldcaresys.entity.HealthRecord;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.HealthGuidanceMapper;
import com.example.oldcaresys.mapper.HealthRecordMapper;
import com.example.oldcaresys.mapper.UserMapper;
import tools.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 固定阈值判断由 Java 完成；AI 只负责把已确认异常转成易读建议。 */
@Service
public class HealthGuidanceCreationService {
    private final HealthRecordMapper healthRecordMapper;
    private final HealthGuidanceMapper guidanceMapper;
    private final UserMapper userMapper;
    private final AiTaskService aiTaskService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public HealthGuidanceCreationService(HealthRecordMapper healthRecordMapper,
                                         HealthGuidanceMapper guidanceMapper,
                                         UserMapper userMapper,
                                         AiTaskService aiTaskService,
                                         ApplicationEventPublisher eventPublisher,
                                         ObjectMapper objectMapper) {
        this.healthRecordMapper = healthRecordMapper;
        this.guidanceMapper = guidanceMapper;
        this.userMapper = userMapper;
        this.aiTaskService = aiTaskService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createForRecord(Long recordId, Long userId) {
        HealthRecord record = healthRecordMapper.selectEntityById(recordId, userId);
        if (record == null) {
            return;
        }
        User user = userMapper.selectById(userId);
        LocalDate abnormalDate = record.getRecordedAt().toLocalDate();
        for (AbnormalMetric abnormal : findAbnormalMetrics(record)) {
            HealthGuidance guidance = new HealthGuidance();
            guidance.setUserId(userId);
            guidance.setHealthRecordId(recordId);
            guidance.setIndicator(abnormal.indicator());
            guidance.setAbnormalDate(abnormalDate);
            guidance.setTriggerSnapshot(snapshot(record, user, abnormal));
            guidance.setType("DATA_SUMMARY");
            guidance.setStatus(AiTaskStatus.PENDING);
            guidance.setIsRead(0);
            guidance.setCreateTime(LocalDateTime.now());
            guidance.setUpdateTime(LocalDateTime.now());
            guidance.setDeleted(0);

            // 唯一索引保证同一用户、指标、日期只创建一次。
            if (guidanceMapper.insertIgnore(guidance) != 1) {
                continue;
            }
            AiTask task = aiTaskService.enqueue(userId, AiTaskType.HEALTH_GUIDANCE,
                    guidance.getId(), "HEALTH_GUIDANCE:" + guidance.getId());
            eventPublisher.publishEvent(new AiTaskCreatedEvent(task.getId()));
        }
    }

    List<AbnormalMetric> findAbnormalMetrics(HealthRecord record) {
        List<AbnormalMetric> values = new ArrayList<>();
        addInteger(values, "SYSTOLIC", record.getSystolic(), 90, 140, "90-139 mmHg");
        addInteger(values, "DIASTOLIC", record.getDiastolic(), 60, 90, "60-89 mmHg");
        addDecimal(values, "BLOOD_SUGAR", record.getBloodSugar(),
                new BigDecimal("3.9"), new BigDecimal("6.1"), true, "3.9-6.1 mmol/L");
        addIntegerUpperInclusive(values, "HEART_RATE", record.getHeartRate(), 60, 100,
                "60-100 次/分");
        addDecimal(values, "BMI", record.getBmi(),
                new BigDecimal("18.5"), new BigDecimal("24"), false, "18.5-23.9");
        return values;
    }

    private void addInteger(List<AbnormalMetric> values, String indicator, Integer value,
                            int minimum, int upperExclusive, String normalRange) {
        if (value != null && (value < minimum || value >= upperExclusive)) {
            values.add(new AbnormalMetric(indicator, String.valueOf(value), normalRange));
        }
    }

    private void addIntegerUpperInclusive(List<AbnormalMetric> values, String indicator, Integer value,
                                          int minimum, int maximum, String normalRange) {
        if (value != null && (value < minimum || value > maximum)) {
            values.add(new AbnormalMetric(indicator, String.valueOf(value), normalRange));
        }
    }

    private void addDecimal(List<AbnormalMetric> values, String indicator, BigDecimal value,
                            BigDecimal minimum, BigDecimal maximum, boolean upperInclusiveNormal,
                            String normalRange) {
        if (value == null) {
            return;
        }
        boolean above = upperInclusiveNormal ? value.compareTo(maximum) > 0 : value.compareTo(maximum) >= 0;
        if (value.compareTo(minimum) < 0 || above) {
            values.add(new AbnormalMetric(indicator, value.stripTrailingZeros().toPlainString(), normalRange));
        }
    }

    private String snapshot(HealthRecord record, User user, AbnormalMetric metric) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("indicator", metric.indicator());
        data.put("value", metric.value());
        data.put("normalRange", metric.normalRange());
        data.put("recordedAt", record.getRecordedAt().toString());
        if (user != null) {
            data.put("ageRange", ageRange(user));
            data.put("gender", user.getGender());
        }
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new IllegalStateException("健康异常快照序列化失败", e);
        }
    }

    private String ageRange(User user) {
        if (user.getBirthDate() == null) {
            return "UNKNOWN";
        }
        int age = Math.max(0, Period.between(user.getBirthDate(), LocalDate.now()).getYears());
        int start = age / 10 * 10;
        return start + "-" + (start + 9);
    }

    record AbnormalMetric(String indicator, String value, String normalRange) {
    }
}
