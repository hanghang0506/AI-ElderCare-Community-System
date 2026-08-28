package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.RefreshTokenMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 分批物理删除已过期 Refresh Token；有效 Token 不受影响。 */
@Service
public class RefreshTokenCleanupService {

    private static final int BATCH_SIZE = 1000;

    private final RefreshTokenMapper mapper;

    public RefreshTokenCleanupService(RefreshTokenMapper mapper) {
        this.mapper = mapper;
    }

    public int cleanup(LocalDateTime now) {
        int total = 0;
        int count;
        do {
            count = mapper.deleteExpired(now, BATCH_SIZE);
            total += count;
        } while (count == BATCH_SIZE);
        return total;
    }
}
