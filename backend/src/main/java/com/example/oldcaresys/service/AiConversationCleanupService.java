package com.example.oldcaresys.service;

import com.example.oldcaresys.mapper.AiConversationMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 分批删除超过六个月的 AI 消息，并隐藏已无消息的过期会话。 */
@Service
public class AiConversationCleanupService {

    private static final int BATCH_SIZE = 500;

    private final AiConversationMapper mapper;

    public AiConversationCleanupService(AiConversationMapper mapper) {
        this.mapper = mapper;
    }

    public int cleanup(LocalDateTime now) {
        LocalDateTime cutoff = now.minusMonths(6);
        int affected = deleteMessages(cutoff);
        affected += deleteEmptySessions(cutoff);
        return affected;
    }

    private int deleteMessages(LocalDateTime cutoff) {
        int total = 0;
        int count;
        do {
            count = mapper.deleteExpiredMessages(cutoff, BATCH_SIZE);
            total += count;
        } while (count == BATCH_SIZE);
        return total;
    }

    private int deleteEmptySessions(LocalDateTime cutoff) {
        int total = 0;
        int count;
        do {
            count = mapper.softDeleteEmptyExpiredSessions(cutoff, BATCH_SIZE);
            total += count;
        } while (count == BATCH_SIZE);
        return total;
    }
}
