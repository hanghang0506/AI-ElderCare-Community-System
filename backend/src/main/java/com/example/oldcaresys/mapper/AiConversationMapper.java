package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.AiConversationMessage;
import com.example.oldcaresys.entity.AiConversationSession;
import com.example.oldcaresys.entity.DTO.AiConversationMessageDTO;
import com.example.oldcaresys.entity.DTO.AiSessionDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiConversationMapper {
    int insertSession(AiConversationSession session);
    AiConversationSession selectOwnedSession(@Param("id") Long id, @Param("userId") Long userId);
    List<AiSessionDTO> selectOwnedSessions(@Param("userId") Long userId);
    int softDeleteSession(@Param("id") Long id, @Param("userId") Long userId);
    int softDeleteMessages(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    int insertMessage(AiConversationMessage message);
    List<AiConversationMessageDTO> selectOwnedMessages(@Param("sessionId") Long sessionId,
                                                       @Param("userId") Long userId);
    List<AiConversationMessage> selectRecentBefore(@Param("sessionId") Long sessionId,
                                                   @Param("userId") Long userId,
                                                   @Param("beforeId") Long beforeId,
                                                   @Param("limit") int limit);
    int finishAssistantMessage(@Param("id") Long id, @Param("userId") Long userId,
                               @Param("message") String message, @Param("status") String status,
                               @Param("errorMessage") String errorMessage,
                               @Param("firstTokenMs") Long firstTokenMs);
    int touchSession(@Param("id") Long id, @Param("userId") Long userId);
    int interruptStaleMessages(@Param("cutoff") java.time.LocalDateTime cutoff);
    int deleteExpiredMessages(@Param("cutoff") java.time.LocalDateTime cutoff,
                              @Param("limit") int limit);
    int softDeleteEmptyExpiredSessions(@Param("cutoff") java.time.LocalDateTime cutoff,
                                       @Param("limit") int limit);
}
