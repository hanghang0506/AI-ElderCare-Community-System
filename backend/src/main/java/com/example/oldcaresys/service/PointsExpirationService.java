package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.PointsMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** 积分过期的可复用执行器，供定时调度和管理员手动补偿共用。 */
@Slf4j
@Service
public class PointsExpirationService {

    private static final int BATCH_USER_LIMIT = 500;

    private final PointsMapper pointsMapper;
    private final PointsService pointsService;

    public PointsExpirationService(PointsMapper pointsMapper, PointsService pointsService) {
        this.pointsMapper = pointsMapper;
        this.pointsService = pointsService;
    }

    public int expireDue(LocalDateTime now) {
        int expiredBatchCount = 0;
        long afterUserId = 0L;
        while (true) {
            List<Long> userIds = pointsMapper.selectUsersWithDueBatches(
                    now, afterUserId, BATCH_USER_LIMIT);
            for (Long userId : userIds) {
                try {
                    expiredBatchCount += pointsService.expireDueForUser(userId, now);
                } catch (Exception e) {
                    // 单个会员失败不影响其他会员，ACTIVE 批次保留给下次重试。
                    log.error("清理到期积分失败，userId={}", userId, e);
                }
            }
            if (userIds.size() < BATCH_USER_LIMIT) {
                break;
            }
            afterUserId = userIds.getLast();
        }
        return expiredBatchCount;
    }
}
