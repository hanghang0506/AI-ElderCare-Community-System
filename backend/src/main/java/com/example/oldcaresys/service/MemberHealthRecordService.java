package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.HealthMetric;
import com.example.oldcaresys.entity.DTO.CreateHealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthMetricAggregateDTO;
import com.example.oldcaresys.entity.DTO.HealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthTrendDTO;
import com.example.oldcaresys.entity.DTO.HealthTrendPointDTO;
import com.example.oldcaresys.entity.HealthRecord;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.HealthRecordMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 会员本人健康记录、BMI 和最近六个月趋势分析。 */
@Service
public class MemberHealthRecordService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final HealthRecordMapper healthRecordMapper;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;

    public MemberHealthRecordService(HealthRecordMapper healthRecordMapper,
                                     UserMapper userMapper,
                                     ApplicationEventPublisher eventPublisher) {
        this.healthRecordMapper = healthRecordMapper;
        this.userMapper = userMapper;
        this.eventPublisher = eventPublisher;
    }

    /** BMI、记录数据和归属用户在服务端统一确定。 */
    @Transactional
    public HealthRecordDTO create(CreateHealthRecordDTO dto, User current) {
        User member = requiredMember(current);
        validateBloodPressure(dto.systolic(), dto.diastolic());
        LocalDateTime now = LocalDateTime.now(ZONE);
        LocalDateTime recordedAt = dto.recordedAt() == null ? now : dto.recordedAt();
        if (recordedAt.isAfter(now)) {
            throw new BizException("记录时间不能晚于当前时间", 400);
        }

        HealthRecord record = new HealthRecord();
        record.setUserId(member.getId());
        record.setSystolic(dto.systolic());
        record.setDiastolic(dto.diastolic());
        record.setBloodSugar(scaleOne(dto.bloodSugar()));
        record.setHeartRate(dto.heartRate());
        record.setWeight(scaleOne(dto.weight()));
        record.setBmi(calculateBmi(dto.weight(), member.getHeight()));
        record.setMemo(normalizeNullable(dto.memo()));
        record.setRecordedAt(recordedAt);
        record.setCreateTime(now);
        record.setUpdateTime(now);
        record.setDeleted(0);
        if (healthRecordMapper.insert(record) != 1 || record.getId() == null) {
            throw new BizException("健康记录保存失败", 500);
        }

        // 当前只发布事件；后续异常判断和健康指导使用 AFTER_COMMIT 监听，不耦合录入事务。
        eventPublisher.publishEvent(new HealthRecordCreatedEvent(record.getId(), member.getId()));
        return requiredOwnedRecord(record.getId(), member.getId());
    }

    public PageInfo<HealthRecordDTO> history(int pageNum, int pageSize, User current) {
        Long userId = requiredMember(current).getId();
        validatePage(pageNum, pageSize);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(healthRecordMapper.selectHistory(userId));
    }

    public HealthRecordDTO detail(Long recordId, User current) {
        return requiredOwnedRecord(recordId, requiredMember(current).getId());
    }

    public HealthTrendDTO trend(String indicator, User current) {
        Long userId = requiredMember(current).getId();
        HealthMetric metric = parseMetric(indicator);
        YearMonth endMonth = YearMonth.now(ZONE);
        YearMonth startMonth = endMonth.minusMonths(5);
        LocalDateTime startTime = startMonth.atDay(1).atStartOfDay();
        LocalDateTime endTime = endMonth.plusMonths(1).atDay(1).atStartOfDay();

        HealthMetricAggregateDTO overall = healthRecordMapper.selectOverallStats(
                userId, metric.name(), startTime, endTime);
        Map<String, HealthMetricAggregateDTO> monthly = healthRecordMapper.selectMonthlyStats(
                        userId, metric.name(), startTime, endTime).stream()
                .collect(Collectors.toMap(HealthMetricAggregateDTO::getMonthKey, Function.identity()));

        List<HealthTrendPointDTO> points = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            String month = startMonth.plusMonths(i).format(MONTH_FORMAT);
            HealthMetricAggregateDTO value = monthly.get(month);
            points.add(value == null
                    ? new HealthTrendPointDTO(month, null, null, null, 0)
                    : new HealthTrendPointDTO(month, scaleOne(value.getAverageValue()),
                    scaleOne(value.getMaxValue()), scaleOne(value.getMinValue()), value.getSampleCount()));
        }
        int sampleCount = overall == null || overall.getSampleCount() == null ? 0 : overall.getSampleCount();
        return new HealthTrendDTO(metric.name(), startMonth.format(MONTH_FORMAT),
                endMonth.format(MONTH_FORMAT),
                overall == null ? null : scaleOne(overall.getAverageValue()),
                overall == null ? null : scaleOne(overall.getMaxValue()),
                overall == null ? null : scaleOne(overall.getMinValue()),
                sampleCount, direction(points), points);
    }

    /** 使用 kg/(m²) 计算，并以四舍五入保留一位小数。 */
    BigDecimal calculateBmi(BigDecimal weight, BigDecimal heightCm) {
        if (heightCm == null || heightCm.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("请先在个人中心完善身高，再录入健康记录", 400);
        }
        BigDecimal heightMeters = heightCm.movePointLeft(2);
        return weight.divide(heightMeters.multiply(heightMeters), 1, RoundingMode.HALF_UP);
    }

    private String direction(List<HealthTrendPointDTO> points) {
        List<BigDecimal> averages = points.stream().map(HealthTrendPointDTO::average)
                .filter(value -> value != null).toList();
        if (averages.size() < 2) {
            return "INSUFFICIENT_DATA";
        }
        int compared = averages.getLast().compareTo(averages.get(averages.size() - 2));
        return compared > 0 ? "UP" : compared < 0 ? "DOWN" : "STABLE";
    }

    private HealthRecordDTO requiredOwnedRecord(Long recordId, Long userId) {
        if (recordId == null || recordId <= 0) {
            throw new BizException("健康记录ID不合法", 400);
        }
        HealthRecordDTO record = healthRecordMapper.selectOwnedById(recordId, userId);
        if (record == null) {
            // 不区分“不存在”和“属于别人”，避免泄露其他会员的记录信息。
            throw new BizException("健康记录不存在", 404);
        }
        return record;
    }

    private User requiredMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以访问自己的健康数据", 403);
        }
        User member = userMapper.selectById(current.getId());
        if (member == null || !"MEMBER".equals(member.getRole())) {
            throw new BizException("会员不存在", 404);
        }
        if (!"ENABLED".equals(member.getStatus())) {
            throw new BizException("会员账号已被禁用", 403);
        }
        return member;
    }

    private void validateBloodPressure(Integer systolic, Integer diastolic) {
        if ((systolic == null) != (diastolic == null)) {
            throw new BizException("收缩压和舒张压必须同时填写", 400);
        }
        if (systolic != null && diastolic >= systolic) {
            throw new BizException("舒张压必须小于收缩压", 400);
        }
    }

    private HealthMetric parseMetric(String value) {
        try {
            return HealthMetric.parse(value);
        } catch (IllegalArgumentException e) {
            throw new BizException("指标仅支持 SYSTOLIC、DIASTOLIC、BLOOD_SUGAR、HEART_RATE、WEIGHT、BMI", 400);
        }
    }

    private BigDecimal scaleOne(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validatePage(int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
    }
}
