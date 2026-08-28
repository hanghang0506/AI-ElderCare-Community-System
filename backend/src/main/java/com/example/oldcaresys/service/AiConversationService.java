package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AiMessageStatus;
import com.example.oldcaresys.entity.AiConversationMessage;
import com.example.oldcaresys.entity.AiConversationSession;
import com.example.oldcaresys.entity.DTO.AiContextMessageDTO;
import com.example.oldcaresys.entity.DTO.AiConversationMessageDTO;
import com.example.oldcaresys.entity.DTO.AiSessionCreateDTO;
import com.example.oldcaresys.entity.DTO.AiSessionDTO;
import com.example.oldcaresys.entity.DTO.AiStreamContext;
import com.example.oldcaresys.entity.DTO.AiStreamRequestDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AiConversationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** AI 会话和消息归属；userId 只来自 JWT 请求上下文。 */
@Service
public class AiConversationService {
    private static final int CONTEXT_MESSAGE_LIMIT = 20;
    private final AiConversationMapper mapper;

    public AiConversationService(AiConversationMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public AiSessionDTO create(AiSessionCreateDTO dto, User current) {
        Long userId = requireMember(current);
        LocalDateTime now = LocalDateTime.now();
        AiConversationSession session = new AiConversationSession();
        session.setUserId(userId);
        session.setSessionName(dto.sessionName().trim());
        session.setCreateTime(now);
        session.setUpdateTime(now);
        session.setDeleted(0);
        if (mapper.insertSession(session) != 1) {
            throw new BizException("AI会话创建失败", 500);
        }
        return new AiSessionDTO(session.getId(), session.getSessionName(), now, now);
    }

    public List<AiSessionDTO> list(User current) {
        return mapper.selectOwnedSessions(requireMember(current));
    }

    public AiSessionDTO detail(Long sessionId, User current) {
        Long userId = requireMember(current);
        AiConversationSession value = requiredOwnedSession(sessionId, userId);
        return new AiSessionDTO(value.getId(), value.getSessionName(),
                value.getCreateTime(), value.getUpdateTime());
    }

    public List<AiConversationMessageDTO> messages(Long sessionId, User current) {
        Long userId = requireMember(current);
        requiredOwnedSession(sessionId, userId);
        return mapper.selectOwnedMessages(sessionId, userId);
    }

    @Transactional
    public boolean delete(Long sessionId, User current) {
        Long userId = requireMember(current);
        requiredOwnedSession(sessionId, userId);
        mapper.softDeleteMessages(sessionId, userId);
        if (mapper.softDeleteSession(sessionId, userId) != 1) {
            throw new BizException("AI会话删除失败", 500);
        }
        return true;
    }

    /** SSE 建立前先保存用户消息和 GENERATING 助手占位消息。 */
    @Transactional
    public AiStreamContext prepareStream(Long sessionId, AiStreamRequestDTO dto, User current) {
        Long userId = requireMember(current);
        requiredOwnedSession(sessionId, userId);
        LocalDateTime now = LocalDateTime.now();

        AiConversationMessage userMessage = message(sessionId, userId, "user",
                dto.message().trim(), AiMessageStatus.SUCCESS, now);
        if (mapper.insertMessage(userMessage) != 1) {
            throw new BizException("用户消息保存失败", 500);
        }

        List<AiConversationMessage> recent = mapper.selectRecentBefore(
                sessionId, userId, userMessage.getId(), CONTEXT_MESSAGE_LIMIT);
        Collections.reverse(recent);
        List<AiContextMessageDTO> history = new ArrayList<>(recent.size());
        for (AiConversationMessage item : recent) {
            history.add(new AiContextMessageDTO(item.getRole(), item.getMessage()));
        }

        AiConversationMessage assistant = message(sessionId, userId, "assistant", "",
                AiMessageStatus.GENERATING, now);
        if (mapper.insertMessage(assistant) != 1) {
            throw new BizException("AI消息占位记录创建失败", 500);
        }
        mapper.touchSession(sessionId, userId);
        return new AiStreamContext(userId, sessionId, assistant.getId(),
                dto.message().trim(), history);
    }

    private AiConversationMessage message(Long sessionId, Long userId, String role,
                                          String content, String status, LocalDateTime now) {
        AiConversationMessage value = new AiConversationMessage();
        value.setSessionId(sessionId);
        value.setUserId(userId);
        value.setRole(role);
        value.setMessage(content);
        value.setStatus(status);
        value.setCreateTime(now);
        value.setUpdateTime(now);
        value.setDeleted(0);
        return value;
    }

    private AiConversationSession requiredOwnedSession(Long sessionId, Long userId) {
        AiConversationSession value = sessionId == null || sessionId <= 0
                ? null : mapper.selectOwnedSession(sessionId, userId);
        if (value == null) {
            // 同一提示同时覆盖“不存在”和“不属于本人”。
            throw new BizException("AI会话不存在", 404);
        }
        return value;
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以使用自己的AI会话", 403);
        }
        return current.getId();
    }
}
