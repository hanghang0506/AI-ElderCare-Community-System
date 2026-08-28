package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.HealthGuidance;
import com.example.oldcaresys.mapper.HealthGuidanceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

/** 指导保存成功后，通过现有 notification_task 可靠投递站内提醒。 */
@Service
public class HealthGuidanceCompletionService {
    private final HealthGuidanceMapper mapper;
    private final NotificationService notificationService;

    public HealthGuidanceCompletionService(HealthGuidanceMapper mapper,
                                           NotificationService notificationService) {
        this.mapper = mapper;
        this.notificationService = notificationService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(Long guidanceId, String content) {
        HealthGuidance guidance = mapper.selectById(guidanceId);
        if (guidance == null) {
            throw new BizException("健康指导不存在", 404);
        }
        String plainContent = toPlainText(content);
        String safeContent = plainContent.length() > 4000 ? plainContent.substring(0, 4000) : plainContent;
        if (!"SUCCESS".equals(guidance.getStatus())) {
            if (mapper.markSuccess(guidanceId, safeContent) != 1) {
                throw new BizException("健康指导保存失败", 500);
            }
        }
        notificationService.notifyHealthReminderAfterCommit(guidance.getUserId(), guidanceId,
                "健康指标提醒", safeContent);
    }

    /** AI 偶尔仍会返回 Markdown；入库前统一转为适合站内消息直接展示的纯文本。 */
    private String toPlainText(String content) {
        if (content == null) {
            throw new BizException("健康指导内容为空", 502);
        }
        String value = content
                .replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "")
                .replaceAll("(?m)^\\s*[-*+]\\s+", "")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .trim();
        if (value.isBlank()) {
            throw new BizException("健康指导内容为空", 502);
        }
        return value;
    }
}
