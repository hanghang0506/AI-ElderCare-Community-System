package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AppointmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 归档两年前已完成/已取消预约，保留报告和业务追溯数据。 */
@Slf4j
@Service
public class AppointmentArchiveService {

    private static final int BATCH_SIZE = 500;

    private final AppointmentMapper mapper;

    public AppointmentArchiveService(AppointmentMapper mapper) {
        this.mapper = mapper;
    }

    public int archive(LocalDate today, LocalDateTime now) {
        LocalDate cutoff = today.minusYears(2);
        int staleNonTerminal = mapper.countStaleNonTerminal(cutoff);
        if (staleNonTerminal > 0) {
            // 异常的待处理历史预约不能静默归档，需要管理员先处理业务状态。
            log.warn("发现超过两年仍未完成的预约，count={}", staleNonTerminal);
        }
        int total = 0;
        int count;
        do {
            count = mapper.archiveDue(cutoff, now, BATCH_SIZE);
            total += count;
        } while (count == BATCH_SIZE);
        return total;
    }
}
